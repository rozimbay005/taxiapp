package uz.rozimbay.taximeter.state

import android.app.Application
import android.location.Location
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uz.rozimbay.taximeter.model.AdminTariff
import uz.rozimbay.taximeter.model.AppTab
import uz.rozimbay.taximeter.model.DriverProfile
import uz.rozimbay.taximeter.model.EarningsSummary
import uz.rozimbay.taximeter.model.TaxiOrder
import uz.rozimbay.taximeter.model.TripReceipt
import uz.rozimbay.taximeter.model.TripStage
import uz.rozimbay.taximeter.notifications.OrderNotifier
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class TaximeterUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val authToken: String = "",
    val currentTab: AppTab = AppTab.ORDERS,
    val tariff: AdminTariff = AdminTariff(),
    val driver: DriverProfile = DriverProfile(),
    val earnings: EarningsSummary = EarningsSummary(),
    val orders: List<TaxiOrder> = emptyList(),
    val completedOrders: List<TripReceipt> = emptyList(),

    val activeOrder: TaxiOrder? = null,
    val tripStage: TripStage = TripStage.ACCEPTED,
    val isDrivingActive: Boolean = false,
    val isWaitButtonEnabled: Boolean = true,
    val isWaitingNow: Boolean = false,

    val distanceKm: Double = 0.0,
    val totalWaitSeconds: Int = 0,
    val waitExtraSum: Long = 0L,
    val currentFareSum: Long = 0L,
    val lastReceipt: TripReceipt? = null,

    val driverLat: Double? = null,
    val driverLng: Double? = null,

    val showMyOrdersScreen: Boolean = false,
    val showPasswordDialog: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true
)

class TaximeterViewModel(application: Application) : AndroidViewModel(application) {

    private val baseUrl = "https://rozimbay.uz/taximeter_api/"

    private val _uiState = MutableStateFlow(TaximeterUiState())
    val uiState: StateFlow<TaximeterUiState> = _uiState.asStateFlow()

    private var seenOrderIds = setOf<Int>()
    private var tickerJob: Job? = null
    private var pollJob: Job? = null
    private var lastTickRealtimeMs: Long = 0L

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun dismissReceipt() {
        _uiState.update { it.copy(lastReceipt = null) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                showMyOrdersScreen = if (tab != AppTab.PROFILE) false else it.showMyOrdersScreen
            )
        }
        if (tab == AppTab.PROFILE && _uiState.value.isLoggedIn) {
            viewModelScope.launch { fetchOrdersAndProfile(initialLoad = true) }
        }
    }

    fun openMyOrders(open: Boolean) {
        _uiState.update { it.copy(showMyOrdersScreen = open) }
    }

    fun openPasswordDialog(open: Boolean) {
        _uiState.update { it.copy(showPasswordDialog = open) }
    }

    fun toggleNotifications(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
    }

    fun syncFromBackgroundService(
        distanceKm: Double,
        totalWaitSeconds: Int,
        waitExtraSum: Long,
        currentFareSum: Long,
        driverLat: Double? = null,
        driverLng: Double? = null
    ) {
        _uiState.update { state ->
            val lat = driverLat ?: state.driverLat
            val lng = driverLng ?: state.driverLng
            val updatedOrders = if (lat != null && lng != null) {
                recalculateOrderDistances(state.orders, lat, lng)
            } else {
                state.orders
            }
            state.copy(
                distanceKm = distanceKm,
                totalWaitSeconds = totalWaitSeconds,
                waitExtraSum = waitExtraSum,
                currentFareSum = if (state.activeOrder != null) state.currentFareSum else currentFareSum,
                driverLat = lat,
                driverLng = lng,
                orders = updatedOrders
            )
        }
    }

    private fun recalculateOrderDistances(
        orders: List<TaxiOrder>,
        driverLat: Double,
        driverLng: Double
    ): List<TaxiOrder> {
        return orders.map { order ->
            val results = FloatArray(1)
            Location.distanceBetween(
                driverLat,
                driverLng,
                order.pickupLat,
                order.pickupLng,
                results
            )
            val km = ((results[0] / 1000.0) * 1.25 * 10.0).roundToInt() / 10.0
            order.copy(approxDistanceKm = km)
        }.sortedBy { it.approxDistanceKm }
    }

    private fun computeFareBreakdown(
        order: TaxiOrder,
        tariff: AdminTariff,
        distanceKm: Double,
        waitSeconds: Int
    ): FareBreakdown {
        val minFare = max(order.baseOrderSum, tariff.minFare)
        val billableMinutes = if (waitSeconds > tariff.freeWaitSeconds) {
            ((waitSeconds - tariff.freeWaitSeconds + 59) / 60)
        } else {
            0
        }
        val waitSum = billableMinutes * tariff.perWaitMinuteRate
        val distanceSum = (distanceKm * tariff.perKmRate).roundToInt().toLong()
        val grossSum = minFare + waitSum + distanceSum
        val commissionSum = (grossSum * tariff.commissionPercent) / 100L
        // Jami summa = minimalka + kutish vaqti + masofa - komissiya
        val netTotalSum = max(0L, grossSum - commissionSum)

        return FareBreakdown(
            minFare = minFare,
            billableMinutes = billableMinutes,
            waitSum = waitSum,
            distanceSum = distanceSum,
            commissionSum = commissionSum,
            netTotalSum = netTotalSum
        )
    }

    private data class FareBreakdown(
        val minFare: Long,
        val billableMinutes: Int,
        val waitSum: Long,
        val distanceSum: Long,
        val commissionSum: Long,
        val netTotalSum: Long
    )

    private fun playOrderAlertSound() {
        val state = _uiState.value
        if (!state.soundEnabled || !state.notificationsEnabled) return
        viewModelScope.launch {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                delay(550)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                delay(600)
                tone.release()
            } catch (_: Exception) {
            }
        }
    }

    fun login(plateNumberRaw: String, password: String) {
        val plate = plateNumberRaw.trim().uppercase(Locale.ROOT)
        if (plate.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "Mashina raqami va parolni kiriting") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, statusMessage = null) }
            try {
                val postData = "plate_number=" + URLEncoder.encode(plate, "UTF-8") +
                    "&password=" + URLEncoder.encode(password, "UTF-8")
                val rawResponse = httpPost("login.php", postData).trim()
                val jsonStart = rawResponse.indexOf('{')
                val jsonText = if (jsonStart >= 0) rawResponse.substring(jsonStart) else rawResponse
                val json = JSONObject(jsonText)

                if (!json.optBoolean("ok", false)) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = json.optString("error", "Kirish amalga oshmadi")
                        )
                    }
                    return@launch
                }

                val token = json.getString("token")
                val driver = parseDriver(json.getJSONObject("driver"))
                val tariff = parseTariff(json.getJSONObject("tariff"))
                val history = parseReceipts(json.optJSONArray("completed_orders") ?: JSONArray())

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoggedIn = true,
                        authToken = token,
                        driver = driver,
                        tariff = tariff,
                        completedOrders = history,
                        currentTab = AppTab.ORDERS
                    )
                }

                fetchOrdersAndProfile(initialLoad = true)
                startOrdersPolling()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Aloqa xatosi (${e.javaClass.simpleName}):${e.localizedMessage ?: "noma'lum"}"
                    )
                }
            }
        }
    }

    fun logout() {
        pollJob?.cancel()
        tickerJob?.cancel()
        seenOrderIds = emptySet()
        _uiState.update {
            TaximeterUiState(statusMessage = "Tizimdan chiqildi")
        }
    }

    private fun startOrdersPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (true) {
                delay(4000L)
                if (_uiState.value.isLoggedIn && _uiState.value.activeOrder == null) {
                    fetchOrdersAndProfile(initialLoad = false)
                }
            }
        }
    }

    fun refreshOrders() {
        viewModelScope.launch {
            fetchOrdersAndProfile(initialLoad = false)
        }
    }

    private suspend fun fetchOrdersAndProfile(initialLoad: Boolean) {
        val token = _uiState.value.authToken
        if (token.isBlank()) return
        try {
            val raw = httpGet("orders.php?token=" + URLEncoder.encode(token, "UTF-8")).trim()
            val jsonStart = raw.indexOf('{')
            val json = JSONObject(if (jsonStart >= 0) raw.substring(jsonStart) else raw)
            if (!json.optBoolean("ok", false)) return

            val tariff = json.optJSONObject("tariff")?.let { parseTariff(it) } ?: _uiState.value.tariff
            val parsedOrders = parseOrders(json.optJSONArray("orders") ?: JSONArray())
            val dLat = _uiState.value.driverLat
            val dLng = _uiState.value.driverLng
            val orders = if (dLat != null && dLng != null) {
                recalculateOrderDistances(parsedOrders, dLat, dLng)
            } else {
                parsedOrders
            }

            val currentIds = orders.map { it.id }.toSet()
            val newOrders = orders.filter { it.id !in seenOrderIds }
            seenOrderIds = currentIds

            if (!initialLoad && newOrders.isNotEmpty()) {
                playOrderAlertSound()
                val latest = newOrders.first()
                OrderNotifier.showNewOrderNotification(
                    context = getApplication(),
                    orderId = latest.id,
                    pickupAddress = latest.pickupAddress,
                    approxDistanceKm = latest.approxDistanceKm,
                    fareSum = latest.baseOrderSum
                )
            }

            val profileRaw = httpGet("profile.php?token=" + URLEncoder.encode(token, "UTF-8")).trim()
            val pStart = profileRaw.indexOf('{')
            val profileJson = JSONObject(if (pStart >= 0) profileRaw.substring(pStart) else profileRaw)
            val driver = profileJson.optJSONObject("driver")?.let { parseDriver(it) } ?: _uiState.value.driver
            val earnings = profileJson.optJSONObject("earnings")?.let { eObj ->
                EarningsSummary(
                    dailySum = eObj.optLong("daily_sum", 0L),
                    weeklySum = eObj.optLong("weekly_sum", 0L),
                    monthlySum = eObj.optLong("monthly_sum", 0L),
                    dailyCount = eObj.optInt("daily_count", 0)
                )
            } ?: _uiState.value.earnings
            val serverHistory = profileJson.optJSONArray("completed_orders")?.let { parseReceipts(it) }
                ?: _uiState.value.completedOrders

            _uiState.update { state ->
                val mergedHistory = if (serverHistory.size >= state.completedOrders.size) {
                    serverHistory
                } else {
                    state.completedOrders
                }
                state.copy(
                    tariff = tariff,
                    orders = orders,
                    driver = driver,
                    earnings = earnings,
                    completedOrders = mergedHistory
                )
            }
        } catch (_: Exception) {
        }
    }

    fun acceptOrder(order: TaxiOrder) {
        val state = _uiState.value
        if (state.driver.balance < state.tariff.minFare) {
            _uiState.update {
                it.copy(statusMessage = "Buyurtma olish uchun balans yetarli emas")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val postData = "token=" + URLEncoder.encode(state.authToken, "UTF-8") +
                    "&order_id=" + order.id
                val res = httpPost("accept_order.php", postData).trim()
                val jStart = res.indexOf('{')
                val json = JSONObject(if (jStart >= 0) res.substring(jStart) else res)
                if (!json.optBoolean("ok", false)) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = json.optString("error", "Buyurtmani qabul qilib bo'lmadi")
                        )
                    }
                    return@launch
                }

                val initialBreakdown = computeFareBreakdown(order, state.tariff, 0.0, 0)
                pollJob?.cancel()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        activeOrder = order,
                        currentTab = AppTab.ACTIVE_TRIP,
                        tripStage = TripStage.ACCEPTED,
                        isDrivingActive = false,
                        isWaitButtonEnabled = true,
                        isWaitingNow = false,
                        distanceKm = 0.0,
                        totalWaitSeconds = 0,
                        waitExtraSum = 0L,
                        currentFareSum = initialBreakdown.netTotalSum,
                        lastReceipt = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Xatolik: ${e.localizedMessage ?: ""}"
                    )
                }
            }
        }
    }

    fun onArrivedSlided() {
        val state = _uiState.value
        val order = state.activeOrder ?: return
        if (state.tripStage != TripStage.ACCEPTED) return

        val breakdown = computeFareBreakdown(order, state.tariff, state.distanceKm, state.totalWaitSeconds)
        _uiState.update {
            it.copy(
                tripStage = TripStage.ARRIVED_IDLE,
                isDrivingActive = false,
                isWaitButtonEnabled = true,
                isWaitingNow = false,
                currentFareSum = breakdown.netTotalSum
            )
        }
    }

    fun onDriveOrPauseClicked() {
        val state = _uiState.value
        if (state.activeOrder == null || state.tripStage == TripStage.ACCEPTED) return

        if (!state.isDrivingActive) {
            _uiState.update {
                it.copy(
                    tripStage = TripStage.DRIVING,
                    isDrivingActive = true,
                    isWaitButtonEnabled = false,
                    isWaitingNow = false
                )
            }
            startMeterLoop()
        } else {
            tickerJob?.cancel()
            _uiState.update {
                it.copy(
                    tripStage = TripStage.ARRIVED_IDLE,
                    isDrivingActive = false,
                    isWaitButtonEnabled = true,
                    isWaitingNow = false
                )
            }
        }
    }

    fun onWaitClicked() {
        val state = _uiState.value
        if (state.activeOrder == null || !state.isWaitButtonEnabled) return

        if (!state.isWaitingNow) {
            _uiState.update {
                it.copy(
                    tripStage = TripStage.WAITING,
                    isWaitingNow = true,
                    isDrivingActive = false
                )
            }
            startMeterLoop()
        } else {
            tickerJob?.cancel()
            _uiState.update {
                it.copy(
                    tripStage = TripStage.ARRIVED_IDLE,
                    isWaitingNow = false
                )
            }
        }
    }

    private fun startMeterLoop() {
        tickerJob?.cancel()
        lastTickRealtimeMs = SystemClock.elapsedRealtime()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val now = SystemClock.elapsedRealtime()
                val elapsedSec = max(1, ((now - lastTickRealtimeMs) / 1000L).toInt())
                lastTickRealtimeMs = now

                val current = _uiState.value
                if (current.activeOrder == null) break

                when {
                    current.isWaitingNow -> {
                        val nextWaitSec = current.totalWaitSeconds + elapsedSec
                        recalculateFare(newDistanceKm = current.distanceKm, newWaitSec = nextWaitSec)
                    }
                    current.isDrivingActive -> {
                        recalculateFare(newDistanceKm = current.distanceKm, newWaitSec = current.totalWaitSeconds)
                    }
                    else -> break
                }
            }
        }
    }

    private fun recalculateFare(newDistanceKm: Double, newWaitSec: Int) {
        val state = _uiState.value
        val order = state.activeOrder ?: return
        val breakdown = computeFareBreakdown(order, state.tariff, newDistanceKm, newWaitSec)

        _uiState.update {
            it.copy(
                distanceKm = newDistanceKm,
                totalWaitSeconds = newWaitSec,
                waitExtraSum = breakdown.waitSum,
                currentFareSum = breakdown.netTotalSum
            )
        }
    }

    fun finishTripSlided() {
        val state = _uiState.value
        val order = state.activeOrder ?: return
        tickerJob?.cancel()

        val breakdown = computeFareBreakdown(order, state.tariff, state.distanceKm, state.totalWaitSeconds)
        val timestamp = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
        val uniqueReceiptId = "CHK-${order.id}-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"

        val receipt = TripReceipt(
            id = uniqueReceiptId,
            orderId = order.id,
            routeText = order.pickupAddress,
            customerPhone = order.customerPhone,
            distanceKm = (state.distanceKm * 100.0).roundToInt() / 100.0,
            totalWaitSeconds = state.totalWaitSeconds,
            billableWaitMinutes = breakdown.billableMinutes,
            waitExtraSum = breakdown.waitSum,
            distanceSum = breakdown.distanceSum,
            totalSum = breakdown.netTotalSum,
            commissionSum = breakdown.commissionSum,
            createdAt = timestamp
        )

        val updatedHistory = listOf(receipt) + state.completedOrders
        val updatedBalance = max(0L, state.driver.balance - breakdown.commissionSum)
        val updatedEarnings = state.earnings.copy(
            dailySum = state.earnings.dailySum + breakdown.netTotalSum,
            weeklySum = state.earnings.weeklySum + breakdown.netTotalSum,
            monthlySum = state.earnings.monthlySum + breakdown.netTotalSum,
            dailyCount = state.earnings.dailyCount + 1
        )

        _uiState.update {
            it.copy(
                activeOrder = null,
                tripStage = TripStage.ACCEPTED,
                isDrivingActive = false,
                isWaitButtonEnabled = true,
                isWaitingNow = false,
                distanceKm = 0.0,
                totalWaitSeconds = 0,
                waitExtraSum = 0L,
                currentFareSum = 0L,
                lastReceipt = receipt,
                completedOrders = updatedHistory,
                earnings = updatedEarnings,
                driver = it.driver.copy(balance = updatedBalance),
                currentTab = AppTab.ORDERS
            )
        }

        viewModelScope.launch {
            try {
                val postData = "token=" + URLEncoder.encode(state.authToken, "UTF-8") +
                    "&order_id=" + order.id +
                    "&distance_km=" + receipt.distanceKm +
                    "&wait_seconds=" + receipt.totalWaitSeconds +
                    "&wait_extra_sum=" + receipt.waitExtraSum +
                    "&total_sum=" + receipt.totalSum +
                    "&commission_sum=" + receipt.commissionSum
                httpPost("complete_order.php", postData)
                startOrdersPolling()
            } catch (_: Exception) {
                startOrdersPolling()
            }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String) {
        if (oldPassword.isBlank() || newPassword.length < 4) {
            _uiState.update {
                it.copy(statusMessage = "Eski parolni va kamida 4 belgili yangi parolni kiriting")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val postData = "token=" + URLEncoder.encode(_uiState.value.authToken, "UTF-8") +
                    "&old_password=" + URLEncoder.encode(oldPassword, "UTF-8") +
                    "&new_password=" + URLEncoder.encode(newPassword, "UTF-8")
                val res = httpPost("change_password.php", postData).trim()
                val jStart = res.indexOf('{')
                val json = JSONObject(if (jStart >= 0) res.substring(jStart) else res)
                if (json.optBoolean("ok", false)) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showPasswordDialog = false,
                            statusMessage = "Parol muvaffaqiyatli o'zgartirildi"
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = json.optString("error", "Parolni o'zgartirib bo'lmadi")
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Xatolik: ${e.localizedMessage ?: ""}"
                    )
                }
            }
        }
    }

    private fun parseDriver(obj: JSONObject): DriverProfile = DriverProfile(
        id = obj.optInt("id", 0),
        fullName = obj.optString("full_name", ""),
        plateNumber = obj.optString("plate_number", ""),
        carModel = obj.optString("car_model", ""),
        phone = obj.optString("phone", ""),
        balance = obj.optLong("balance", 0L)
    )

    private fun parseTariff(obj: JSONObject): AdminTariff = AdminTariff(
        minFare = obj.optLong("min_fare", 8000L),
        perKmRate = obj.optLong("per_km_rate", 2500L),
        freeWaitSeconds = obj.optInt("free_wait_seconds", 120),
        perWaitMinuteRate = obj.optLong("per_wait_minute_rate", 1000L),
        commissionPercent = obj.optInt("commission_percent", 10)
    )

    private fun parseOrders(arr: JSONArray): List<TaxiOrder> {
        val list = mutableListOf<TaxiOrder>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                TaxiOrder(
                    id = o.optInt("id"),
                    pickupAddress = o.optString("pickup_address", ""),
                    dropoffAddress = o.optString("dropoff_address", ""),
                    customerPhone = o.optString("customer_phone", ""),
                    baseOrderSum = o.optLong("base_order_sum", 0L),
                    approxDistanceKm = o.optDouble("approx_distance_km", 0.0),
                    pickupLat = o.optDouble("pickup_lat", 42.4602),
                    pickupLng = o.optDouble("pickup_lng", 59.6103)
                )
            )
        }
        return list
    }

    private fun parseReceipts(arr: JSONArray): List<TripReceipt> {
        val list = mutableListOf<TripReceipt>()
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            val rawCode = r.optString("receipt_code", "")
            val uniqueId = if (rawCode.isNotBlank()) {
                "$rawCode-$i"
            } else {
                "CHK-${r.optInt("id")}-$i"
            }
            list.add(
                TripReceipt(
                    id = uniqueId,
                    orderId = r.optInt("order_id", 0),
                    routeText = r.optString("route_text", ""),
                    customerPhone = r.optString("customer_phone", ""),
                    distanceKm = r.optDouble("distance_km", 0.0),
                    totalWaitSeconds = r.optInt("wait_seconds", 0),
                    billableWaitMinutes = r.optInt("billable_wait_minutes", 0),
                    waitExtraSum = r.optLong("wait_extra_sum", 0L),
                    distanceSum = r.optLong("distance_sum", 0L),
                    totalSum = r.optLong("total_sum", 0L),
                    commissionSum = r.optLong("commission_sum", 0L),
                    createdAt = r.optString("created_at", "")
                )
            )
        }
        return list
    }

    private suspend fun httpGet(endpoint: String): String = withContext(Dispatchers.IO) {
        val url = URL(baseUrl + endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun httpPost(endpoint: String, formBody: String): String = withContext(Dispatchers.IO) {
        val url = URL(baseUrl + endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                writer.write(formBody)
                writer.flush()
            }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            BufferedReader(InputStreamReader(stream, "UTF-8")).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
