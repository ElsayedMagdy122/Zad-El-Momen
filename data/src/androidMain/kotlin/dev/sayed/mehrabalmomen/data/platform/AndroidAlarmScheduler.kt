package dev.sayed.mehrabalmomen.data.platform

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import dev.sayed.mehrabalmomen.domain.model.AlarmTask
import dev.sayed.mehrabalmomen.domain.repository.prayer.AlarmScheduler

/**
 * Android implementation of [AlarmScheduler] using [AlarmManager].
 * Uses AlarmManager.setAlarmClock as primary for prayers to guarantee wakeup from deep Doze mode.
 */
class AndroidAlarmScheduler(
    private val context: Context
) : AlarmScheduler {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    @SuppressLint("ScheduleExactAlarm")
    override fun schedule(requestCode: Int, triggerAtMillis: Long, task: AlarmTask) {
        if (triggerAtMillis <= System.currentTimeMillis() || alarmManager == null) return

        val intent = mapTaskToIntent(task, requestCode)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()

        try {
            when {
                task is AlarmTask.Prayer && canExact -> {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        requestCode,
                        Intent().apply {
                            setClassName(context, "dev.sayed.mehrabalmomen.presentation.screen.azan.AzanActivity")
                            action = "dev.sayed.mehrabalmomen.ACTION_AZAN_UI_$requestCode"
                            data = Uri.parse("azan://alarm/$requestCode")
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                            )
                            putExtra("PRAYER_NAME", task.prayerName)
                            putExtra("PRAYER_TIME_MILLIS", task.prayerTimeMillis)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                        pendingIntent
                    )
                    Log.d(TAG, "Scheduled AlarmClock: task=${task.prayerName} req=$requestCode at=$triggerAtMillis")
                }
                canExact -> {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                    Log.d(TAG, "Scheduled ExactAndAllowWhileIdle: task=$task req=$requestCode at=$triggerAtMillis")
                }
                else -> {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                    Log.w(TAG, "Exact alarm permission missing; fell back to setAndAllowWhileIdle: task=$task req=$requestCode at=$triggerAtMillis")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Primary alarm scheduling failed for task=$task req=$requestCode; falling back", e)
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (fallbackError: Exception) {
                Log.e(TAG, "Fallback alarm scheduling failed for task=$task req=$requestCode", fallbackError)
            }
        }
    }

    override fun cancel(requestCode: Int, task: AlarmTask) {
        if (alarmManager == null) return
        val intent = mapTaskToIntent(task, requestCode)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pi)
        pi.cancel()
    }

    override fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return alarmManager?.canScheduleExactAlarms() ?: true
    }

    private fun mapTaskToIntent(task: AlarmTask, requestCode: Int): Intent {
        return when (task) {
            is AlarmTask.Prayer -> {
                Intent().apply {
                    setClassName(context, "dev.sayed.mehrabalmomen.presentation.reciver.AzanAlarmReceiver")
                    action = "dev.sayed.mehrabalmomen.ACTION_AZAN_RECEIVER_$requestCode"
                    data = Uri.parse("azan://receiver/$requestCode")
                    putExtra("PRAYER_NAME", task.prayerName)
                    putExtra("PRAYER_TIME_MILLIS", task.prayerTimeMillis)
                }
            }
            is AlarmTask.DailyRefresh -> {
                Intent().apply {
                    setClassName(context, "dev.sayed.mehrabalmomen.presentation.reciver.DailyRefreshReceiver")
                    action = "dev.sayed.mehrabalmomen.ACTION_DAILY_REFRESH_$requestCode"
                }
            }
            is AlarmTask.Reminder -> {
                Intent().apply {
                    setClassName(context, "dev.sayed.mehrabalmomen.presentation.reciver.ReminderAlarmReceiver")
                    action = "dev.sayed.mehrabalmomen.ACTION_REMINDER_$requestCode"
                    putExtra("REMINDER_ID", task.reminderId)
                    putExtra("REMINDER_TITLE", task.title)
                    putExtra("REMINDER_BODY", task.body)
                    putExtra("REMINDER_TYPE_EXTRA", task.typeName)
                    putExtra("REMINDER_SOUND", task.soundName)
                }
            }
        }
    }

    private companion object {
        const val TAG = "AZAN_DEBUG"
    }
}
