package uz.rozimbay.taximeter.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import uz.rozimbay.taximeter.MainActivity
import uz.rozimbay.taximeter.state.NotificationGuard
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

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

    fun playPleasantOrderTone(context: Context) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = if (uri != null) RingtoneManager.getRingtone(context, uri) else null
            if (ringtone != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }
                ringtone.play()
                return
            }
        } catch (_: Exception) {
        }

        // Fallback: yumshoq C5 (523.25 Hz) -> E5 (659.25 Hz) -> G5 (783.99 Hz) akkord ohangi
        playSoftChime()
    }

    private fun playSoftChime() {
        val sampleRate = 22050
        val notes = listOf(523.25 to 120, 659.25 to 120, 783.99 to 220)
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val pcm = ShortArray(totalSamples)

        var offset = 0
        for ((freq, durationMs) in notes) {
            val count = (sampleRate * durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                // Yumshoq kirish va so'nish (envelope)
                val fadeIn = (i / (sampleRate * 0.015)).coerceIn(0.0, 1.0)
                val fadeOut = ((count - i) / (sampleRate * 0.04)).coerceIn(0.0, 1.0)
                val env = fadeIn * fadeOut
                val sample = sin(2.0 * PI * freq * t) * env * 0.35
                if (offset + i < pcm.size) {
                    pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().toShort()
                }
            }
            offset += count
        }

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
        } catch (_: Exception) {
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
