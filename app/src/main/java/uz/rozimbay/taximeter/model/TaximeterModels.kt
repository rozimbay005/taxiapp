package uz.rozimbay.taximeter.model

enum class AppTab {
    ORDERS,
    ACTIVE_TRIP,
    PROFILE
}

enum class TripStage {
    ACCEPTED,
    ARRIVED_IDLE,
    WAITING,
    DRIVING
}

data class AdminTariff(
    val minFare: Long = 8000L,
    val perKmRate: Long = 2500L,
    val freeWaitSeconds: Int = 120,
    val perWaitMinuteRate: Long = 1000L,
    val commissionPercent: Int = 10
)

data class DriverProfile(
    val id: Int = 0,
    val fullName: String = "",
    val plateNumber: String = "",
    val carModel: String = "",
    val phone: String = "",
    val balance: Long = 0L
)

data class EarningsSummary(
    val dailySum: Long = 0L,
    val weeklySum: Long = 0L,
    val monthlySum: Long = 0L,
    val dailyCount: Int = 0
)

data class TaxiOrder(
    val id: Int,
    val pickupAddress: String,
    val dropoffAddress: String,
    val customerPhone: String,
    val baseOrderSum: Long,
    val approxDistanceKm: Double,
    val pickupLat: Double = 42.4602,
    val pickupLng: Double = 59.6103
)

data class TripReceipt(
    val id: String,
    val orderId: Int,
    val routeText: String,
    val customerPhone: String,
    val distanceKm: Double,
    val totalWaitSeconds: Int,
    val billableWaitMinutes: Int,
    val waitExtraSum: Long,
    val distanceSum: Long,
    val totalSum: Long,
    val commissionSum: Long,
    val createdAt: String
)
