package uz.rozimbay.taximeter.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.rozimbay.taximeter.MainActivity
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class LiveMeterSnapshot(
    val isServiceRunning: Boolean = false,
    val isDrivingActive: Boolean = false,
    val isWaitingNow: Boolean = false,
    val distanceKm: Double = 0.0,
    val totalWaitSeconds: Int = 0,
    val waitExtraSum: Long = 0L,
    val currentFareSum: Long = 0L,
    val lastLat: Double? = null,
    val lastLng: Double? = null
)

class TaximeterForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private var timerJob: Job? = null

    private var baseFare: Long = 8000L
    private var perKmRate: Long = 2500L
    private var freeWaitSeconds: Int = 120
    private var perWaitMinuteRate: Long = 1000L
    private var lastLocation: Location? = null
    private var lastTickMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification("Taksimetr fon rejimida faol", "0.00 km • 0 so'm")
        )
        startLocationUpdates()
        startClockLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONFIGURE_TRIP -> {
                baseFare = intent.getLongExtra(EXTRA_BASE_FARE, baseFare)
                perKmRate = intent.getLongExtra(EXTRA_PER_KM_RATE, perKmRate)
                freeWaitSeconds = intent.getIntExtra(EXTRA_FREE_WAIT_SEC, freeWaitSeconds)
                perWaitMinuteRate = intent.getLongExtra(EXTRA_WAIT_MIN_RATE, perWaitMinuteRate)
                val resetTrip = intent.getBooleanExtra(EXTRA_RESET_TRIP, false)
                val driving = intent.getBooleanExtra(EXTRA_IS_DRIVING, _liveState.value.isDrivingActive)
                val waiting = intent.getBooleanExtra(EXTRA_IS_WAITING, _liveState.value.isWaitingNow)

                if (resetTrip) {
                    lastLocation = null
                    _liveState.update {
                        it.copy(
                            isServiceRunning = true,
                            isDrivingActive = driving,
                            isWaitingNow = waiting,
                            distanceKm = 0.0,
                            totalWaitSeconds = 0,
                            waitExtraSum = 0L,
                            currentFareSum = baseFare
                        )
                    }
                } else {
                    _liveState.update {
                        it.copy(
                            isServiceRunning = true,
                            isDrivingActive = driving,
                            isWaitingNow = waiting
                        )
                    }
                    recalculate()
                }
                updateNotification()
            }

            ACTION_STOP_SERVICE -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                lastLocation = loc
                _liveState.update {
                    it.copy(lastLat = loc.latitude, lastLng = loc.longitude)
                }
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2500L)
            .setMinUpdateIntervalMillis(1500L)
            .setMinUpdateDistanceMeters(3f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                if (loc.hasAccuracy() && loc.accuracy > 35f) return

                val prev = lastLocation
                lastLocation = loc

                val state = _liveState.value
                val addedKm = if (prev != null && state.isDrivingActive) {
                    val meters = prev.distanceTo(loc)
                    if (meters >= 4f && meters < 500f) meters / 1000.0 else 0.0
                } else {
                    0.0
                }

                _liveState.update {
                    it.copy(
                        distanceKm = it.distanceKm + addedKm,
                        lastLat = loc.latitude,
                        lastLng = loc.longitude
                    )
                }
                if (addedKm > 0.0) {
                    recalculate()
                    updateNotification()
                }
            }
        }
        locationCallback = callback
        fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun startClockLoop() {
        timerJob?.cancel()
        lastTickMs = SystemClock.elapsedRealtime()
        timerJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                val now = SystemClock.elapsedRealtime()
                val elapsedSec = max(1, ((now - lastTickMs) / 1000L).toInt())
                lastTickMs = now

                val current = _liveState.value
                if (current.isWaitingNow) {
                    _liveState.update { it.copy(totalWaitSeconds = it.totalWaitSeconds + elapsedSec) }
                    recalculate()
                    updateNotification()
                }
            }
        }
    }

    private fun recalculate() {
        val current = _liveState.value
        val billableMinutes = if (current.totalWaitSeconds > freeWaitSeconds) {
            ((current.totalWaitSeconds - freeWaitSeconds + 59) / 60)
        } else {
            0
        }
        val waitSum = billableMinutes * perWaitMinuteRate
        val distanceSum = (current.distanceKm * perKmRate).roundToInt().toLong()
        val total = baseFare + distanceSum + waitSum

        _liveState.update {
            it.copy(
                waitExtraSum = waitSum,
                currentFareSum = total
            )
        }
    }

    private fun updateNotification() {
        val s = _liveState.value
        val kmStr = String.format(Locale.US, "%.2f km", s.distanceKm)
        val sumStr = "${s.currentFareSum} so'm"
        val statusText = when {
            s.isWaitingNow -> "Kutish rejimi (${s.totalWaitSeconds}s)"
            s.isDrivingActive -> "Safar davom etmoqda"
            else -> "Online • Fon rejimida"
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(statusText, "$kmStr • $sumStr"))
    }

    private fun buildNotification(title: String, content: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Taximeter Fon Xizmati",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        timerJob?.cancel()
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        _liveState.update {
            it.copy(isServiceRunning = false, isDrivingActive = false, isWaitingNow = false)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "taximeter_fg_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_CONFIGURE_TRIP = "uz.rozimbay.taximeter.ACTION_CONFIGURE_TRIP"
        const val ACTION_STOP_SERVICE = "uz.rozimbay.taximeter.ACTION_STOP_SERVICE"

        const val EXTRA_BASE_FARE = "extra_base_fare"
        const val EXTRA_PER_KM_RATE = "extra_per_km_rate"
        const val EXTRA_FREE_WAIT_SEC = "extra_free_wait_sec"
        const val EXTRA_WAIT_MIN_RATE = "extra_wait_min_rate"
        const val EXTRA_RESET_TRIP = "extra_reset_trip"
        const val EXTRA_IS_DRIVING = "extra_is_driving"
        const val EXTRA_IS_WAITING = "extra_is_waiting"

        private val _liveState = MutableStateFlow(LiveMeterSnapshot())
        val liveState: StateFlow<LiveMeterSnapshot> = _liveState.asStateFlow()

        fun startOrUpdate(
            context: Context,
            baseFare: Long,
            perKmRate: Long,
            freeWaitSeconds: Int,
            perWaitMinuteRate: Long,
            isDriving: Boolean,
            isWaiting: Boolean,
            resetTrip: Boolean = false
        ) {
            val intent = Intent(context, TaximeterForegroundService::class.java).apply {
                action = ACTION_CONFIGURE_TRIP
                putExtra(EXTRA_BASE_FARE, baseFare)
                putExtra(EXTRA_PER_KM_RATE, perKmRate)
                putExtra(EXTRA_FREE_WAIT_SEC, freeWaitSeconds)
                putExtra(EXTRA_WAIT_MIN_RATE, perWaitMinuteRate)
                putExtra(EXTRA_IS_DRIVING, isDriving)
                putExtra(EXTRA_IS_WAITING, isWaiting)
                putExtra(EXTRA_RESET_TRIP, resetTrip)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, TaximeterForegroundService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }
    }
}
