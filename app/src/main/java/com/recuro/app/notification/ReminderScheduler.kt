package com.recuro.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Uses AlarmManager.setAndAllowWhileIdle (inexact, no special permission
 * needed) rather than setExactAndAllowWhileIdle -- a reminder landing a few
 * minutes off "7:45 AM" is completely fine for this use case, and avoiding
 * SCHEDULE_EXACT_ALARM sidesteps extra Play Console review scrutiny for a
 * small utility app. Each alarm reschedules itself for the next day when it
 * fires (see ReminderReceiver), so this only needs to be called once per
 * occurrence when the reminder is created/changed, plus once after device
 * reboot (alarms don't survive a restart).
 */
object ReminderScheduler {

    fun schedule(context: Context, trackerId: Long, occurrenceId: Long, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val triggerTime = nextTriggerTimeMillis(hour, minute)
        val pendingIntent = buildPendingIntent(context, trackerId, occurrenceId)

        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
    }

    fun cancel(context: Context, trackerId: Long, occurrenceId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, trackerId, occurrenceId))
    }

    /** Computes the next occurrence of hour:minute -- today if it hasn't passed yet, else tomorrow. */
    fun nextTriggerTimeMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (trigger.timeInMillis <= now.timeInMillis) {
            trigger.add(Calendar.DAY_OF_YEAR, 1)
        }
        return trigger.timeInMillis
    }

    private fun buildPendingIntent(context: Context, trackerId: Long, occurrenceId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TRACKER_ID, trackerId)
            putExtra(ReminderReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
        }
        // requestCode derived from occurrenceId so each occurrence's alarm/pending
        // intent is independently addressable (unique per occurrence, not tracker).
        val requestCode = occurrenceId.toInt()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
