package dev.sayed.mehrabalmomen.data.platform

import dev.sayed.mehrabalmomen.domain.model.AlarmTask
import dev.sayed.mehrabalmomen.domain.repository.prayer.AlarmScheduler
import dev.sayed.mehrabalmomen.domain.repository.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import platform.Foundation.NSUserDefaults
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.time.ExperimentalTime

class IosAlarmScheduler(
    private val settingsRepository: SettingsRepository,
) : AlarmScheduler {

    init {
        requestNotificationPermission()
    }

    private fun requestNotificationPermission() {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        ) { granted, _ ->
            NSUserDefaults.standardUserDefaults.setBool(granted, "ios_notification_permission_granted")
        }
    }

    @OptIn(ExperimentalTime::class)
    override fun schedule(requestCode: Int, triggerAtMillis: Long, task: AlarmTask) {
        val currentTime = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val delayMillis = triggerAtMillis - currentTime
        println("IosAlarmScheduler: schedule called for requestCode=$requestCode, task=$task, triggerAt=$triggerAtMillis, currentTime=$currentTime, delayMillis=$delayMillis")

        if (delayMillis <= 0L) {
            println("IosAlarmScheduler: [IGNORED] Trigger time is in the past or now (delayMillis=$delayMillis)")
            return
        }

        val triggerDate = Instant.fromEpochMilliseconds(triggerAtMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
        val isFriday = triggerDate.dayOfWeek == DayOfWeek.FRIDAY

        val (title, body, soundFileName) = when (task) {
            is AlarmTask.Prayer -> {
                val prayerLabel = getPrayerDisplayName(task.prayerName, isFriday)
                val selectedMoazenFile = try {
                    runBlocking { settingsRepository.observeSelectedMoazen().first() }
                } catch (_: Exception) {
                    "azan_makkah.mp3"
                }
                val moazenBaseName = selectedMoazenFile.removeSuffix(".mp3").ifBlank { "azan_makkah" }
                Triple("حَيَّ عَلَى الصَّلاةِ", "حان الآن موعد أذان $prayerLabel", "$moazenBaseName.mp3")
            }
            is AlarmTask.Reminder -> {
                val customFile = task.soundName
                    ?.removeSuffix(".mp3")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { "$it.mp3" }
                Triple(task.title.ifBlank { "تنبيه" }, task.body, customFile)
            }
            is AlarmTask.DailyRefresh -> {
                println("IosAlarmScheduler: [IGNORED] DailyRefresh task")
                return
            }
        }

        val customSound: UNNotificationSound? = soundFileName?.let {
            try {
                UNNotificationSound.soundNamed(it)
            } catch (_: Exception) {
                null
            }
        }

        val sound = customSound ?: UNNotificationSound.defaultSound()

        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(sound)
        }

        val intervalSeconds = (delayMillis.toDouble() / 1000.0).coerceAtLeast(1.0)
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            timeInterval = intervalSeconds,
            repeats = false
        )

        val identifier = "reminder_alarm_$requestCode"
        val request = UNNotificationRequest.requestWithIdentifier(
            identifier = identifier,
            content = content,
            trigger = trigger
        )

        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(request) { error ->
            if (error != null) {
                println("IosAlarmScheduler: [ERROR] Failed to schedule notification '$identifier': ${error.localizedDescription}")
            } else {
                println("IosAlarmScheduler: [SUCCESS] Scheduled '$identifier' in ${intervalSeconds}s (Title: $title, Sound: ${soundFileName ?: "default"})")
            }
        }
    }

    override fun cancel(requestCode: Int, task: AlarmTask) {
        val identifier = "reminder_alarm_$requestCode"
        println("IosAlarmScheduler: cancel called for identifier=$identifier")
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(listOf(identifier))
    }

    override fun hasPermission(): Boolean {
        return NSUserDefaults.standardUserDefaults.boolForKey("ios_notification_permission_granted")
    }

    // 5 days * 5 prayers = 25 pending notifications, leaving ample headroom under iOS's 64-notification limit
    override val maxScheduleDays: Int = 5

    private fun getPrayerDisplayName(name: String, isFriday: Boolean): String = when (name.uppercase()) {
        "FAJR" -> "الفجر"
        "ZUHR", "DHUHR" -> if (isFriday) "الجمعة" else "الظهر"
        "ASR" -> "العصر"
        "MAGHRIB" -> "المغرب"
        "ISHA" -> "العشاء"
        else -> name
    }
}
