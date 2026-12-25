package dev.sayed.mehrabalmomen.presentation.reciver

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.sayed.mehrabalmomen.domain.entity.prayer.Prayer
import dev.sayed.mehrabalmomen.domain.usecase.PrayerSchedulingUseCase
import dev.sayed.mehrabalmomen.presentation.screen.azan.AzanActivity
import dev.sayed.mehrabalmomen.presentation.service.PrayerAlarmService
import dev.sayed.mehrabalmomen.presentation.utils.Constants.PRAYER_NAME_KEY
import dev.sayed.mehrabalmomen.presentation.utils.Constants.PRAYER_TIME_MILLIS_KEY
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

class AzanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prayerName = intent?.getStringExtra(PRAYER_NAME_KEY) ?: "FAJR"
        val prayerTimeMillis = intent?.getLongExtra(PRAYER_TIME_MILLIS_KEY, System.currentTimeMillis())
            ?: System.currentTimeMillis()

        Log.d(TAG, "AzanAlarmReceiver triggered for prayer=$prayerName timeMillis=$prayerTimeMillis")

        val wakeLock = try {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ZadElMomen:AzanWakeLock"
            )?.apply {
                acquire(30_000L)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to acquire wakeLock in AzanAlarmReceiver", e)
            null
        }

        // 1. Immediately launch AzanActivity using the AlarmManager receiver exemption (best for Android 14+ lockscreen UI)
        val activityLaunched = try {
            val azanIntent = Intent(context, AzanActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                )
                putExtra(PRAYER_NAME_KEY, prayerName)
                putExtra(PRAYER_TIME_MILLIS_KEY, prayerTimeMillis)
            }
            val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ActivityOptions.makeBasic().apply {
                    setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                }.toBundle()
            } else {
                null
            }
            context.startActivity(azanIntent, options)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Direct AzanActivity launch from receiver failed for $prayerName", e)
            false
        }

        // 2. Start the foreground service to play Azan audio and hold notification (with fallback if blocked)
        val serviceIntent = Intent(context, PrayerAlarmService::class.java).apply {
            putExtra(PRAYER_NAME_KEY, prayerName)
            putExtra(PRAYER_TIME_MILLIS_KEY, prayerTimeMillis)
            putExtra(PrayerAlarmService.EXTRA_ACTIVITY_LAUNCHED, activityLaunched)
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start PrayerAlarmService for $prayerName; showing fallback notification", e)
            showFallbackNotification(context, prayerName, prayerTimeMillis)
        }

        // Proactively refresh and top up rolling 7-day alarm window
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prayerUseCase = GlobalContext.get().get<PrayerSchedulingUseCase>()
                prayerUseCase.rescheduleTodayPrayerAlarms()
                dev.sayed.mehrabalmomen.presentation.widget.PrayerTimesWidgetProvider.updateAllWidgets(context)
            } catch (e: Exception) {
                Log.e(TAG, "Error refreshing prayer alarms/widgets after $prayerName", e)
            } finally {
                try {
                    if (wakeLock?.isHeld == true) {
                        wakeLock.release()
                    }
                } catch (_: Exception) {
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AZAN_DEBUG"
        const val FALLBACK_CHANNEL_ID = "azan_fallback_channel"
        const val FALLBACK_NOTIFICATION_ID = 1003

        @SuppressLint("MissingPermission", "FullScreenIntentPolicy")
        fun showFallbackNotification(
            context: Context,
            prayerName: String,
            prayerTimeMillis: Long
        ) {
            try {
                val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return
                val defaultAlarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val channel = NotificationChannel(
                        FALLBACK_CHANNEL_ID,
                        "تنبيه الأذان الاحتياطي",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        setSound(defaultAlarmSound, audioAttributes)
                        enableVibration(true)
                        enableLights(true)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                    notificationManager.createNotificationChannel(channel)
                }

                val hasPostPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

                if (!hasPostPermission) {
                    Log.w(TAG, "POST_NOTIFICATIONS not granted; cannot show fallback notification for $prayerName")
                    return
                }

                val prayerLabel = when (runCatching { Prayer.PrayerName.valueOf(prayerName) }.getOrNull()) {
                    Prayer.PrayerName.FAJR -> "الفجر"
                    Prayer.PrayerName.ZUHR -> "الظهر"
                    Prayer.PrayerName.ASR -> "العصر"
                    Prayer.PrayerName.MAGHRIB -> "المغرب"
                    Prayer.PrayerName.ISHA -> "العشاء"
                    null -> "الصلاة"
                }

                val openIntent = Intent(context, AzanActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                    putExtra(PRAYER_NAME_KEY, prayerName)
                    putExtra(PRAYER_TIME_MILLIS_KEY, prayerTimeMillis)
                }
                val openPendingIntent = PendingIntent.getActivity(
                    context,
                    FALLBACK_NOTIFICATION_ID,
                    openIntent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )

                val notification = NotificationCompat.Builder(context, FALLBACK_CHANNEL_ID)
                    .setContentTitle("أذان $prayerLabel")
                    .setContentText("حان الآن موعد أذان $prayerLabel")
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setSound(defaultAlarmSound)
                    .setContentIntent(openPendingIntent)
                    .setFullScreenIntent(openPendingIntent, true)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setAutoCancel(true)
                    .build()

                NotificationManagerCompat.from(context).notify(FALLBACK_NOTIFICATION_ID, notification)
                Log.d(TAG, "Fallback notification posted for $prayerName")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to post fallback notification for $prayerName", e)
            }
        }
    }
}
