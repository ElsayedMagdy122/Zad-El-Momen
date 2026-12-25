package dev.sayed.mehrabalmomen.data.platform

import android.annotation.SuppressLint
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.sayed.mehrabalmomen.domain.model.ReminderNotification
import dev.sayed.mehrabalmomen.domain.repository.notification.NotificationScheduler

/**
 * Android implementation of [NotificationScheduler] using [NotificationManager].
 */
class AndroidNotificationScheduler(
    private val context: Context
) : NotificationScheduler {

    @SuppressLint("MissingPermission")
    override fun showReminder(notification: ReminderNotification) {
        val rawSoundName = notification.soundName?.removeSuffix(".mp3")?.trim().orEmpty()
        val soundResId = if (rawSoundName.isNotEmpty()) {
            context.resources.getIdentifier(rawSoundName, "raw", context.packageName)
        } else {
            0
        }

        val soundUri = if (soundResId != 0) {
            Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$soundResId")
        } else {
            if (rawSoundName.isNotEmpty()) {
                Log.w(TAG, "Pre-prayer sound raw/$rawSoundName not found; using default reminder channel")
            }
            null
        }

        val channelId = if (soundUri != null) {
            "pre_prayer_channel_$rawSoundName"
        } else {
            CHANNEL_ID
        }

        createNotificationChannel(channelId = channelId, soundName = rawSoundName, soundUri = soundUri)

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                notification.id,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val iconResId = context.resources.getIdentifier("ic_reminder", "drawable", context.packageName)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(if (iconResId != 0) iconResId else android.R.drawable.ic_dialog_info)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (soundUri != null) {
            builder.setSound(soundUri)
        }

        if (hasPermission()) {
            NotificationManagerCompat.from(context).notify(notification.id, builder.build())
            Log.d(TAG, "Reminder notification posted: id=${notification.id} channel=$channelId sound=$rawSoundName")
        }
    }

    override fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createNotificationChannel(
        channelId: String,
        soundName: String,
        soundUri: Uri?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelDisplayName = if (soundUri != null) {
                val prayerLabel = when (soundName) {
                    "approach_fajr" -> "الفجر"
                    "approach_dhuhr" -> "الظهر"
                    "approach_jumuah" -> "الجمعة"
                    "approach_asr" -> "العصر"
                    "approach_maghrib" -> "المغرب"
                    "approach_isha" -> "العشاء"
                    else -> soundName
                }
                "تنبيه قبل صلاة $prayerLabel"
            } else {
                "الأذكار والتنبيهات"
            }
            val channel = NotificationChannel(
                channelId,
                channelDisplayName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                if (soundUri != null) {
                    val audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    setSound(soundUri, audioAttributes)
                }
            }
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "AZAN_DEBUG"
        private const val CHANNEL_ID = "reminder_channel"
    }
}
