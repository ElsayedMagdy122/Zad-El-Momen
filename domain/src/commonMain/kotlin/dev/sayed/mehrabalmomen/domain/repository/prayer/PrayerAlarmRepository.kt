package dev.sayed.mehrabalmomen.domain.repository.prayer


import dev.sayed.mehrabalmomen.domain.entity.prayer.PrayerAlarm
import dev.sayed.mehrabalmomen.domain.model.RescheduleResult

interface PrayerAlarmRepository {
    fun reschedule(prayers: List<PrayerAlarm>) : RescheduleResult

    /** Maximum number of days ahead to schedule in the rolling window for the current platform. */
    fun getMaxScheduleDays(): Int = 7
}