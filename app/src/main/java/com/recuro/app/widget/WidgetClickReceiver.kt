package com.recuro.app.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.recuro.app.RecuroApplication
import com.recuro.app.data.repository.EntryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WidgetClickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE) return
        val trackerId = intent.getLongExtra(EXTRA_TRACKER_ID, -1L)
        val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)
        val receivedStatusId = intent.getLongExtra(EXTRA_RECEIVED_STATUS_ID, -1L)
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        if (trackerId == -1L || occurrenceId == -1L || receivedStatusId == -1L || appWidgetId == -1) return

        val pendingResult = goAsync()
        val app = context.applicationContext as RecuroApplication

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val today = EntryRepository.todayInDeviceZone()
                val existing = app.entryRepository
                    .observeEntriesForTrackerOnDate(trackerId, today)
                    .first()
                    .firstOrNull { it.occurrenceId == occurrenceId }

                if (existing != null && existing.statusId == receivedStatusId) {
                    app.entryRepository.clearEntry(existing)
                } else {
                    app.entryRepository.recordEntry(trackerId, occurrenceId, today, receivedStatusId, null)
                }

                val appWidgetManager = AppWidgetManager.getInstance(context)
                val views = RecuroWidgetProvider.buildViews(context, appWidgetId)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.recuro.app.widget.ACTION_TOGGLE"
        const val EXTRA_TRACKER_ID = "trackerId"
        const val EXTRA_OCCURRENCE_ID = "occurrenceId"
        const val EXTRA_RECEIVED_STATUS_ID = "receivedStatusId"
    }
}
