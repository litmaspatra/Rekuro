package com.rekuro.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.rekuro.app.RekuroApplication
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.widget.WidgetRefresher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val trackerId = intent.getLongExtra(EXTRA_TRACKER_ID, -1L)
        val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)
        val statusId = intent.getLongExtra(EXTRA_STATUS_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (trackerId == -1L || occurrenceId == -1L || statusId == -1L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as RekuroApplication

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.entryRepository.recordEntry(
                    trackerId = trackerId,
                    occurrenceId = occurrenceId,
                    date = EntryRepository.todayInDeviceZone(),
                    statusId = statusId,
                    reasonId = null
                )
                WidgetRefresher.refreshAll(context)
                if (notificationId != -1) {
                    NotificationManagerCompat.from(context).cancel(notificationId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_TRACKER_ID = "trackerId"
        const val EXTRA_OCCURRENCE_ID = "occurrenceId"
        const val EXTRA_STATUS_ID = "statusId"
        const val EXTRA_NOTIFICATION_ID = "notificationId"
    }
}
