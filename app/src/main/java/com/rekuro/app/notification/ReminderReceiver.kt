package com.rekuro.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.rekuro.app.RekuroApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val trackerId = intent.getLongExtra(EXTRA_TRACKER_ID, -1L)
        val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)
        if (trackerId == -1L || occurrenceId == -1L) return

        // goAsync() keeps the receiver (and its process) alive long enough for
        // the suspend DB lookups below to finish -- BroadcastReceivers are
        // normally killed the instant onReceive() returns.
        val pendingResult = goAsync()
        val app = context.applicationContext as RekuroApplication

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val tracker = app.trackerRepository.observeTracker(trackerId).first() ?: return@launch
                if (tracker.tracker.archived) return@launch

                val occurrence = tracker.occurrences.firstOrNull { it.id == occurrenceId } ?: return@launch

                val today = com.rekuro.app.data.repository.EntryRepository.todayInDeviceZone()
                val alreadyMarked = app.entryRepository.getEntryForOccurrenceOnDate(trackerId, occurrenceId, today) != null
                val scheduledToday = app.entryRepository
                    .computeDayStatusesInRange(tracker, today, today, today)
                    .firstOrNull()
                    ?.color != com.rekuro.app.data.model.DayColor.NOT_SCHEDULED

                if (scheduledToday && !alreadyMarked && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                    ReminderNotifier.show(context, tracker, occurrence)
                }

                // These alarms are one-shot. Re-arm only while this occurrence
                // still has a reminder configured.
                val hour = occurrence.reminderHour
                val minute = occurrence.reminderMinute
                if (hour != null && minute != null) {
                    ReminderScheduler.schedule(context, trackerId, occurrenceId, hour, minute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_TRACKER_ID = "trackerId"
        const val EXTRA_OCCURRENCE_ID = "occurrenceId"
    }
}
