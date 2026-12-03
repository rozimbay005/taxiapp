package uz.rozimbay.taximeter.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import uz.rozimbay.taximeter.MainActivity
import uz.rozimbay.taximeter.state.NotificationGuard
import java.util.Locale

object OrderNotifier {

    private const val CHANNEL_ID = "new_orders_channel"
    private const val CHANNEL_NAME = "Yangi Buyurtmalar"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Yangi taksi buyurtmalari haqida bildirishnomalar"
                enableVibration(true)
                if (soundUri != null) {
                    setSound(soundUri, attrs)
                }
            }

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun showNewOrderNotification(
        context: Context,
        orderId: Int,
        pickupAddress: String,
        approxDistanceKm: Double,
        fareSum: Long
    ) {
        if (!NotificationGuard.hasNotificationPermission(context)) return

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            orderId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val kmFormatted = String.format(Locale.US, "%.1f km", approxDistanceKm)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Yangi buyurtma ($kmFormatted)")
            .setContentText("$pickupAddress • $fareSum so'm")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(2000 + orderId, notification)
    }
}
