package dev.sayed.mehrabalmomen.data.prayer.repository

import dev.sayed.mehrabalmomen.domain.entity.prayer.PrayerAlarm
import dev.sayed.mehrabalmomen.domain.model.AlarmTask
import dev.sayed.mehrabalmomen.domain.model.RescheduleResult
import dev.sayed.mehrabalmomen.domain.repository.prayer.AlarmScheduler
import dev.sayed.mehrabalmomen.domain.repository.prayer.PrayerAlarmRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class PrayerAlarmRepositoryImpl(
    private val alarmScheduler: AlarmScheduler
) : PrayerAlarmRepository {

    override fun reschedule(prayers: List<PrayerAlarm>): RescheduleResult {
        scheduleEnabledPrayerAlarms(prayers)
        scheduleMidnight()
        return RescheduleResult.Success
    }

    override fun getMaxScheduleDays(): Int = alarmScheduler.maxScheduleDays

    private fun scheduleEnabledPrayerAlarms(prayers: List<PrayerAlarm>) {
        prayers.forEach { prayer ->
            val task = AlarmTask.Prayer(prayer.name.name, prayer.timeMillis)
            if (prayer.enabled) {
                alarmScheduler.schedule(prayer.id, prayer.timeMillis, task)
            } else {
                alarmScheduler.cancel(prayer.id, task)
            }
        }
    }

    private fun scheduleMidnight() {
        alarmScheduler.schedule(
            MIDNIGHT_ROLLOVER_REQUEST_CODE,
            calculateNextMidnightMillis(),
            AlarmTask.DailyRefresh
        )
    }

    private fun calculateNextMidnightMillis(): Long {
        val now = Clock.System.now()
        val zone = TimeZone.currentSystemDefault()
        val tomorrow = now.toLocalDateTime(zone).date.plus(1, DateTimeUnit.DAY)
        return tomorrow.atTime(0, 1, 0).toInstant(zone).toEpochMilliseconds()
    }

    private companion object {
        const val MIDNIGHT_ROLLOVER_REQUEST_CODE = 99
    }
}
