package dev.sayed.mehrabalmomen.domain.usecase

import dev.sayed.mehrabalmomen.domain.entity.location.Location
import dev.sayed.mehrabalmomen.domain.entity.prayer.Prayer
import dev.sayed.mehrabalmomen.domain.entity.prayer.PrayerAlarm
import dev.sayed.mehrabalmomen.domain.model.RescheduleResult
import dev.sayed.mehrabalmomen.domain.repository.prayer.PrayerAlarmRepository
import dev.sayed.mehrabalmomen.domain.repository.prayer.PrayerNotificationsRepository
import dev.sayed.mehrabalmomen.domain.repository.prayer.PrayerRepository
import dev.sayed.mehrabalmomen.domain.repository.settings.SettingsRepository
import dev.sayed.mehrabalmomen.domain.utils.Logger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Use case responsible for coordinating the calculation and scheduling of prayer alarms.
 * It retrieves the user's prayer settings, calculates daily times, and persists a 7-day rolling window of alarms.
 */
@OptIn(ExperimentalTime::class)
class PrayerSchedulingUseCase(
    private val settingsRepository: SettingsRepository,
    private val prayerRepository: PrayerRepository,
    private val schedulerRepository: PrayerAlarmRepository,
    private val notificationsRepository: PrayerNotificationsRepository,
    private val logger: Logger
) {

    private val rescheduleMutex = Mutex()

    /**
     * Re-calculates and schedules prayer alarms for the platform's rolling window
     * (e.g. 7 days on Android, 5 days on iOS to stay comfortably below the 64-notification cap).
     * Scheduling a multi-day rolling window ensures prayer alarms remain set even if midnight rollover triggers
     * are delayed by system Doze or background execution restrictions.
     */
    suspend fun rescheduleTodayPrayerAlarms(): RescheduleResult = rescheduleMutex.withLock {
        val today = Clock.System.todayIn(TimeZone.Companion.currentSystemDefault())
        val daysToSchedule = schedulerRepository.getMaxScheduleDays().coerceIn(1, 7)
        val allAlarms = mutableListOf<PrayerAlarm>()

        for (dayOffset in 0 until daysToSchedule) {
            val date = today.plus(dayOffset, DateTimeUnit.DAY)
            val prayers = getDailyPrayers(date)
            val alarms = setupAlarmsForDate(prayers, dayOffset)
            allAlarms.addAll(alarms)
        }

        return@withLock schedulerRepository.reschedule(allAlarms)
    }

    private suspend fun getDailyPrayers(date: LocalDate): List<Prayer> {
        val settings = settingsRepository.observeAppSettings().first().prayerSettings
        return prayerRepository.getDailyPrayers(
            madhab = settings.madhab,
            calculationMethod = settings.calculationMethod,
            location = Location(
                latitude = settings.location.latitude,
                longitude = settings.location.longitude,
            ),
            date = date
        )
    }

    private suspend fun setupAlarmsForDate(prayers: List<Prayer>, dayOffset: Int): List<PrayerAlarm> {
        val notifications = notificationsRepository.observeAll().first()
        return prayers.map { prayer ->
            PrayerAlarm(
                id = prayer.name.alarmId(dayOffset),
                name = prayer.name,
                timeMillis = prayer.time.toEpochMilliseconds(),
                enabled = notifications[prayer.name] ?: true
            ).apply {
                logger.d("AZAN_DEBUG", "PrayerAlarm (dayOffset=$dayOffset): $this")
            }
        }
    }

    /**
     * Maps a prayer name and day offset to a unique integer ID used for system alarms.
     * Day 0 (today): 10, 20, 30, 40, 50
     * Day 1 (tomorrow): 110, 120, 130, 140, 150
     * ...
     */
    private fun Prayer.PrayerName.alarmId(dayOffset: Int): Int {
        val baseId = when (this) {
            Prayer.PrayerName.FAJR -> 10
            Prayer.PrayerName.ZUHR -> 20
            Prayer.PrayerName.ASR -> 30
            Prayer.PrayerName.MAGHRIB -> 40
            Prayer.PrayerName.ISHA -> 50
        }
        return (dayOffset * 100) + baseId
    }
}
