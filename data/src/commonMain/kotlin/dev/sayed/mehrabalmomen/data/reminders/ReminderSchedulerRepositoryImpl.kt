package dev.sayed.mehrabalmomen.data.reminders

import dev.sayed.mehrabalmomen.domain.entity.location.Location
import dev.sayed.mehrabalmomen.domain.entity.prayer.Prayer
import dev.sayed.mehrabalmomen.domain.model.AlarmTask
import dev.sayed.mehrabalmomen.domain.model.ReminderConfig
import dev.sayed.mehrabalmomen.domain.model.ReminderType
import dev.sayed.mehrabalmomen.domain.model.RescheduleResult
import dev.sayed.mehrabalmomen.domain.repository.prayer.AlarmScheduler
import dev.sayed.mehrabalmomen.domain.repository.prayer.PrayerRepository
import dev.sayed.mehrabalmomen.domain.repository.reminders.ReminderSchedulerRepository
import dev.sayed.mehrabalmomen.domain.repository.reminders.ReminderSettingsRepository
import dev.sayed.mehrabalmomen.domain.repository.reminders.TriggerStrategyFactory
import dev.sayed.mehrabalmomen.domain.repository.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ReminderSchedulerRepositoryImpl(
    private val settingsRepository: ReminderSettingsRepository,
    private val alarmScheduler: AlarmScheduler,
    private val prayerRepository: PrayerRepository,
    private val appSettingsRepository: SettingsRepository
) : ReminderSchedulerRepository {

    @OptIn(ExperimentalTime::class)
    override suspend fun rescheduleAll(): RescheduleResult {
        if (!alarmScheduler.hasPermission()) {
            return RescheduleResult.PermissionRequired
        }
        val reminders = settingsRepository.observeAllReminders().first()
        reminders.forEach { reminder ->
            if (reminder.type == ReminderType.BEFORE_PRAYER) {
                scheduleBeforePrayerReminders(reminder)
            } else {
                val requestCode = 20000 + reminder.id.toInt()
                val task = AlarmTask.Reminder(
                    reminderId = reminder.id,
                    title = reminder.title,
                    body = reminder.description,
                    typeName = reminder.type?.name
                )
                alarmScheduler.cancel(requestCode, task)

                if (reminder.isEnabled) {
                    val strategy = TriggerStrategyFactory.getStrategy(reminder.recurrence)
                    val triggerMillis = strategy.calculateNextTrigger(reminder.hour, reminder.minute)
                    alarmScheduler.schedule(requestCode, triggerMillis, task)
                }
            }
        }
        return RescheduleResult.Success
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun scheduleBeforePrayerReminders(reminder: ReminderConfig) {
        val days = 0..1
        days.forEach { d ->
            Prayer.PrayerName.entries.forEach { prayerName ->
                val requestCode = 30000 + (d * 10) + prayerName.ordinal
                alarmScheduler.cancel(
                    requestCode,
                    AlarmTask.Reminder(reminderId = reminder.id, typeName = ReminderType.BEFORE_PRAYER.name)
                )
            }
        }

        if (!reminder.isEnabled) return

        val appSettings = appSettingsRepository.observeAppSettings().first().prayerSettings
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val location = Location(
            latitude = appSettings.location.latitude,
            longitude = appSettings.location.longitude
        )

        val now = Clock.System.now().toEpochMilliseconds()
        val durationMinutes = reminder.minute.coerceAtLeast(1)
        val offsetMs = durationMinutes * 60 * 1000L

        days.forEach { d ->
            val date = today.plus(d, DateTimeUnit.DAY)
            val isFriday = date.dayOfWeek == DayOfWeek.FRIDAY
            val todayPrayers = runCatching {
                prayerRepository.getDailyPrayers(
                    madhab = appSettings.madhab,
                    calculationMethod = appSettings.calculationMethod,
                    location = location,
                    date = date
                )
            }.getOrNull() ?: return@forEach

            todayPrayers.forEach { prayer ->
                val requestCode = 30000 + (d * 10) + prayer.name.ordinal
                val triggerMillis = prayer.time.toEpochMilliseconds() - offsetMs
                if (triggerMillis > now) {
                    val isJumuah = prayer.name == Prayer.PrayerName.ZUHR && isFriday
                    val soundName = when (prayer.name) {
                        Prayer.PrayerName.FAJR -> "approach_fajr"
                        Prayer.PrayerName.ZUHR -> if (isJumuah) "approach_jumuah" else "approach_dhuhr"
                        Prayer.PrayerName.ASR -> "approach_asr"
                        Prayer.PrayerName.MAGHRIB -> "approach_maghrib"
                        Prayer.PrayerName.ISHA -> "approach_isha"
                    }
                    val prayerLabel = when (prayer.name) {
                        Prayer.PrayerName.FAJR -> "الفجر"
                        Prayer.PrayerName.ZUHR -> if (isJumuah) "الجمعة" else "الظهر"
                        Prayer.PrayerName.ASR -> "العصر"
                        Prayer.PrayerName.MAGHRIB -> "المغرب"
                        Prayer.PrayerName.ISHA -> "العشاء"
                    }
                    val title = if (isJumuah) {
                        "اقترب موعد صلاة الجمعة"
                    } else {
                        reminder.title.ifBlank { "اقترب موعد صلاة $prayerLabel" }
                    }
                    val body = if (isJumuah) {
                        "اقترب موعد أذان الجمعة، استعد للوضوء والصلاة"
                    } else {
                        reminder.description.ifBlank { "اقترب موعد أذان $prayerLabel، استعد للوضوء والصلاة" }
                    }
                    val task = AlarmTask.Reminder(
                        reminderId = reminder.id,
                        title = title,
                        body = body,
                        typeName = ReminderType.BEFORE_PRAYER.name,
                        soundName = soundName
                    )
                    alarmScheduler.schedule(requestCode, triggerMillis, task)
                }
            }
        }
    }

    companion object {
        const val REMINDER_TYPE_EXTRA = "REMINDER_TYPE_EXTRA"
    }
}
