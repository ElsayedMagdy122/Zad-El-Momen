package dev.sayed.mehrabalmomen.presentation.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dev.sayed.mehrabalmomen.domain.entity.prayer.Prayer
import dev.sayed.mehrabalmomen.domain.model.audio.AudioPlayerStatus
import dev.sayed.mehrabalmomen.domain.model.audio.AudioSource
import dev.sayed.mehrabalmomen.domain.repository.audio.AudioPlayer
import dev.sayed.mehrabalmomen.domain.repository.settings.SettingsRepository
import dev.sayed.mehrabalmomen.presentation.screen.azan.AzanActivity
import dev.sayed.mehrabalmomen.presentation.utils.Constants.ACTION_STOP_AZAN
import dev.sayed.mehrabalmomen.presentation.utils.Constants.ACTION_STOP_AZAN_UI
import dev.sayed.mehrabalmomen.presentation.utils.Constants.PRAYER_NAME_KEY
import dev.sayed.mehrabalmomen.presentation.utils.Constants.PRAYER_TIME_MILLIS_KEY
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.koin.android.ext.android.inject

class PrayerAlarmService : Service() {

    private val audioPlayer: AudioPlayer by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var wakeLock: PowerManager.WakeLock? = null
    private var playbackObserverJob: Job? = null
    private var autoStopJob: Job? = null
    private var hasTriedFallbackAudio = false
    private var currentPrayerName = "FAJR"
    private var currentPrayerTimeMillis = 0L

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        acquireWakeLock()
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ZadElMomen:PrayerAlarmServiceWakeLock"
            )?.apply {
                acquire(300_000L) // 5 minutes max
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_AZAN) {
            stopAzanInternal()
            return START_NOT_STICKY
        }

        createNotificationChannel()

        val prayerName = intent?.getStringExtra(PRAYER_NAME_KEY) ?: "FAJR"
        val prayerTimeMillis = intent?.getLongExtra(PRAYER_TIME_MILLIS_KEY, 0L) ?: 0L
        currentPrayerName = prayerName
        currentPrayerTimeMillis = prayerTimeMillis
        hasTriedFallbackAudio = false

        val prayerEnum = runCatching { Prayer.PrayerName.valueOf(prayerName) }
            .getOrDefault(Prayer.PrayerName.FAJR)

        val notification = createSilentNotification(prayerEnum, prayerName, prayerTimeMillis)
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, foregroundType)

        playAzan()

        val alreadyLaunched = intent?.getBooleanExtra(EXTRA_ACTIVITY_LAUNCHED, false) ?: false
        if (!alreadyLaunched) {
            try {
                val azanActivityIntent = Intent(this, AzanActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    )
                    putExtra(PRAYER_NAME_KEY, prayerName)
                    putExtra(PRAYER_TIME_MILLIS_KEY, prayerTimeMillis)
                }
                startActivity(azanActivityIntent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to launch AzanActivity directly from PrayerAlarmService", e)
            }
        }

        return START_NOT_STICKY
    }

    private var isMuted = false

    private fun setMutedInternal(muted: Boolean) {
        isMuted = muted
        audioPlayer.setVolume(if (muted) 0f else 1f)
    }

    private fun stopAzanInternal() {
        audioPlayer.setVolume(1f)
        audioPlayer.stop()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager?.cancel(NOTIFICATION_ID)

        try {
            val stopUiIntent = Intent(ACTION_STOP_AZAN_UI).apply {
                setPackage(packageName)
            }
            sendBroadcast(stopUiIntent)
        } catch (_: Exception) {
        }

        releaseWakeLock()
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SILENT_AZAN_CHANNEL_ID,
                "أذان الصلاة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    @SuppressLint("FullScreenIntentPolicy")
    private fun createSilentNotification(
        prayerEnum: Prayer.PrayerName,
        prayerName: String,
        prayerTimeMillis: Long
    ): Notification {
        val stopIntent = Intent(this, PrayerAlarmService::class.java).apply {
            action = ACTION_STOP_AZAN
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val fullScreenIntent = Intent(this, AzanActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(PRAYER_NAME_KEY, prayerName)
            putExtra(PRAYER_TIME_MILLIS_KEY, prayerTimeMillis)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            0,
            fullScreenIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = "أذان ${prayerEnum.getDisplayName()}"

        return NotificationCompat.Builder(this, SILENT_AZAN_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText("حان الآن موعد أذان ${prayerEnum.getDisplayName()}")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stopPendingIntent)
            .build()
    }

    private fun playAzan() {
        playbackObserverJob?.cancel()
        autoStopJob?.cancel()

        serviceScope.launch {
            try {
                var selectedMoazen = settingsRepository.observeSelectedMoazen().first()
                    .removeSuffix(".mp3")
                if (selectedMoazen.isBlank()) {
                    selectedMoazen = DEFAULT_MOAZEN
                    hasTriedFallbackAudio = true
                }
                Log.d(TAG, "Playing azan resource: $selectedMoazen for $currentPrayerName")
                audioPlayer.play(AudioSource.LocalResource(selectedMoazen))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read/play selected moazen; falling back to $DEFAULT_MOAZEN", e)
                hasTriedFallbackAudio = true
                audioPlayer.play(AudioSource.LocalResource(DEFAULT_MOAZEN))
            }
            if (isMuted) {
                audioPlayer.setVolume(0f)
            }
        }

        playbackObserverJob = serviceScope.launch {
            audioPlayer.playerState.collect { state ->
                when (state.status) {
                    AudioPlayerStatus.ENDED -> {
                        Log.d(TAG, "Azan playback ended normally")
                        stopAzanInternal()
                    }
                    AudioPlayerStatus.ERROR -> {
                        Log.e(TAG, "Azan playback error: ${state.errorMessage}")
                        if (!hasTriedFallbackAudio) {
                            hasTriedFallbackAudio = true
                            Log.w(TAG, "Retrying azan playback with default resource: $DEFAULT_MOAZEN")
                            audioPlayer.play(AudioSource.LocalResource(DEFAULT_MOAZEN))
                        } else {
                            postFallbackNotification()
                            stopAzanInternal()
                        }
                    }
                    else -> Unit
                }
            }
        }

        autoStopJob = serviceScope.launch {
            delay(300_000L)
            if (isRunning()) {
                Log.w(TAG, "Azan auto-stop timeout reached")
                stopAzanInternal()
            }
        }
    }

    @SuppressLint("MissingPermission", "FullScreenIntentPolicy")
    private fun postFallbackNotification() {
        try {
            val notificationManager = getSystemService(NotificationManager::class.java) ?: return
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
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (!hasPostPermission) return

            val prayerEnum = runCatching { Prayer.PrayerName.valueOf(currentPrayerName) }
                .getOrDefault(Prayer.PrayerName.FAJR)
            val prayerLabel = prayerEnum.getDisplayName()

            val openIntent = Intent(this, AzanActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(PRAYER_NAME_KEY, currentPrayerName)
                putExtra(PRAYER_TIME_MILLIS_KEY, currentPrayerTimeMillis)
            }
            val openPendingIntent = PendingIntent.getActivity(
                this,
                FALLBACK_NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(this, FALLBACK_CHANNEL_ID)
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

            NotificationManagerCompat.from(this).notify(FALLBACK_NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to post fallback notification from PrayerAlarmService", e)
        }
    }

    override fun onDestroy() {
        instance = null
        audioPlayer.setVolume(1f)
        audioPlayer.release()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun Prayer.PrayerName.getDisplayName(): String = when (this) {
        Prayer.PrayerName.FAJR -> "الفجر"
        Prayer.PrayerName.ZUHR -> "الظهر"
        Prayer.PrayerName.ASR -> "العصر"
        Prayer.PrayerName.MAGHRIB -> "المغرب"
        Prayer.PrayerName.ISHA -> "العشاء"
    }

    companion object {
        const val EXTRA_ACTIVITY_LAUNCHED = "EXTRA_ACTIVITY_LAUNCHED"
        private const val TAG = "AZAN_DEBUG"
        private const val DEFAULT_MOAZEN = "azan_makkah"
        private const val NOTIFICATION_ID = 1001
        private const val FALLBACK_NOTIFICATION_ID = 1003
        private const val SILENT_AZAN_CHANNEL_ID = "azan_playback_silent_channel"
        private const val FALLBACK_CHANNEL_ID = "azan_fallback_channel"

        @Volatile
        private var instance: PrayerAlarmService? = null

        fun isRunning(): Boolean = instance != null

        fun stopAzan() {
            instance?.stopAzanInternal()
        }

        fun setMuted(muted: Boolean) {
            instance?.setMutedInternal(muted)
        }
    }
}
