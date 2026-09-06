package com.rekuro.app.notification

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rekuro.app.RekuroApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val app = context.applicationContext as RekuroApplication

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val trackers = app.trackerRepository.observeActiveTrackers().first()
                for (tracker in trackers) {
                    for (occurrence in tracker.occurrences) {
                        val hour = occurrence.reminderHour
                        val minute = occurrence.reminderMinute
                        if (hour != null && minute != null) {
                            ReminderScheduler.schedule(context, tracker.tracker.id, occurrence.id, hour, minute)
                        }
                    }
                }
                // Refresh all widgets immediately after boot (date may have changed)
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val ids = appWidgetManager.getAppWidgetIds(
                    android.content.ComponentName(context, com.rekuro.app.widget.RekuroWidgetProvider::class.java)
                )
                for (id in ids) {
                    val views = com.rekuro.app.widget.RekuroWidgetProvider.buildViews(context, id)
                    appWidgetManager.updateAppWidget(id, views)
                }
                com.rekuro.app.widget.MidnightWidgetReceiver.schedule(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
