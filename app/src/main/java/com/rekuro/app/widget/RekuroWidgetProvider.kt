package com.rekuro.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.rekuro.app.MainActivity
import com.rekuro.app.R
import com.rekuro.app.RekuroApplication
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.domain.DateUtils
import com.rekuro.app.domain.PricingEngine
import com.rekuro.app.domain.ScheduleEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class RekuroWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) {
                    try {
                        val views = buildViews(context, appWidgetId)
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    } catch (e: Exception) {
                        val fallback = RemoteViews(context.packageName, R.layout.widget_loading)
                        appWidgetManager.updateAppWidget(appWidgetId, fallback)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            WidgetPrefs.removeTrackerId(context, appWidgetId)
        }
    }

    companion object {
        private const val MAX_ROWS = 3

        suspend fun buildViews(context: Context, appWidgetId: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_rekuro)
            val app = context.applicationContext as RekuroApplication
            val trackerId = WidgetPrefs.getTrackerId(context, appWidgetId)

            if (trackerId == null) {
                showNotConfigured(context, views, appWidgetId)
                return views
            }

            val tracker = app.trackerRepository.observeTracker(trackerId).first()
            if (tracker == null || tracker.tracker.archived) {
                showNotConfigured(context, views, appWidgetId)
                return views
            }

            views.setViewVisibility(R.id.widget_not_configured, View.GONE)
            views.setViewVisibility(R.id.widget_content, View.VISIBLE)

            val today = EntryRepository.todayInDeviceZone()
            val entries = app.entryRepository.observeEntriesForTrackerOnDate(trackerId, today).first()
            val holidays = app.database.holidayDao().observeAll().first()
            val isScheduledToday = ScheduleEngine.isScheduled(tracker.tracker, today, holidays)
            val entryByOccurrence = entries.associateBy { it.occurrenceId }
            val statusById = tracker.statuses.associateBy { it.id }
            val receivedStatus = tracker.statuses.firstOrNull { it.counts }
            val reasonById = tracker.reasons.associateBy { it.id }

            views.setTextViewText(R.id.widget_header, "${tracker.tracker.icon} ${tracker.tracker.name}")
            views.setTextViewText(
                R.id.widget_date,
                "${today.dayOfMonth} ${DateUtils.MONTH_NAMES[today.monthNumber - 1]}"
            )

            val openAppIntent = buildOpenAppPendingIntent(
                context = context,
                trackerId = tracker.tracker.id,
                requestCode = appWidgetId * 16 + 15
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_date, openAppIntent)
            views.setOnClickPendingIntent(R.id.widget_footer, openAppIntent)

            val skipActiveColor = ContextCompat.getColor(context, R.color.widget_skip_active)
            val skipIdleColor = ContextCompat.getColor(context, R.color.widget_text_secondary)

            data class RowIds(val rowId: Int, val labelId: Int, val checkId: Int, val skipId: Int, val skipLabelId: Int)
            val rowIds = listOf(
                RowIds(R.id.row1, R.id.row1_label, R.id.row1_check, R.id.row1_skip, R.id.row1_skip_label),
                RowIds(R.id.row2, R.id.row2_label, R.id.row2_check, R.id.row2_skip, R.id.row2_skip_label),
                RowIds(R.id.row3, R.id.row3_label, R.id.row3_check, R.id.row3_skip, R.id.row3_skip_label)
            )
            val occurrences = tracker.occurrences.sortedBy { it.sortOrder }.take(MAX_ROWS)

            rowIds.forEachIndexed { index, ids ->
                val occurrence = occurrences.getOrNull(index)
                if (occurrence == null) {
                    views.setViewVisibility(ids.rowId, View.GONE)
                    views.setViewVisibility(ids.skipLabelId, View.GONE)
                    return@forEachIndexed
                }
                views.setViewVisibility(ids.rowId, View.VISIBLE)
                views.setTextViewText(ids.labelId, occurrence.label)

                val currentEntry = entryByOccurrence[occurrence.id]
                val isReceived = currentEntry != null && currentEntry.statusId == receivedStatus?.id
                val isSkipped = currentEntry != null && !isReceived
                views.setTextViewText(ids.checkId, if (isReceived) "☑" else "☐")

                views.setTextColor(ids.skipId, if (isSkipped) skipActiveColor else skipIdleColor)
                views.setTextViewText(ids.skipId, if (isSkipped) "✓ Skip" else "Skip")

                val skipReason = currentEntry?.reasonId?.let { reasonById[it]?.text }
                if (isSkipped && skipReason != null) {
                    views.setViewVisibility(ids.skipLabelId, View.VISIBLE)
                    views.setTextViewText(ids.skipLabelId, "↳ $skipReason")
                } else if (isSkipped) {
                    views.setViewVisibility(ids.skipLabelId, View.VISIBLE)
                    views.setTextViewText(ids.skipLabelId, "↳ Skipped")
                } else {
                    views.setViewVisibility(ids.skipLabelId, View.GONE)
                }

                val pendingIntent = buildTogglePendingIntent(
                    context = context,
                    trackerId = tracker.tracker.id,
                    occurrenceId = occurrence.id,
                    receivedStatusId = receivedStatus?.id ?: -1L,
                    appWidgetId = appWidgetId,
                    requestCode = appWidgetId * 16 + index
                )
                views.setOnClickPendingIntent(ids.checkId, pendingIntent)
                views.setOnClickPendingIntent(ids.labelId, pendingIntent)

                val skipPendingIntent = buildSkipPendingIntent(
                    context = context,
                    trackerId = tracker.tracker.id,
                    occurrenceId = occurrence.id,
                    appWidgetId = appWidgetId,
                    requestCode = appWidgetId * 16 + 8 + index
                )
                views.setOnClickPendingIntent(ids.skipId, skipPendingIntent)
            }

            val occurrenceCount = tracker.occurrences.size.coerceAtLeast(1)
            var receivedCount = 0
            var amount = 0.0
            for (entry in entries) {
                val status = statusById[entry.statusId] ?: continue
                val occurrence = tracker.occurrences.firstOrNull { it.id == entry.occurrenceId } ?: continue
                if (status.counts) receivedCount++
                amount += PricingEngine.amountForEntry(tracker.tracker, occurrence, status, occurrenceCount)
            }

            val footerText = if (!isScheduledToday && entries.isEmpty()) {
                "Off schedule today"
            } else {
                "$receivedCount received · ₹${amount.roundToInt()}"
            }
            views.setTextViewText(R.id.widget_footer, footerText)

            return views
        }

        private fun showNotConfigured(context: Context, views: RemoteViews, appWidgetId: Int) {
            views.setViewVisibility(R.id.widget_not_configured, View.VISIBLE)
            views.setViewVisibility(R.id.widget_content, View.GONE)
            val openAppIntent = buildOpenAppPendingIntent(
                context = context,
                trackerId = -1L,
                requestCode = appWidgetId * 16 + 15
            )
            views.setOnClickPendingIntent(R.id.widget_not_configured, openAppIntent)
        }

        private fun buildOpenAppPendingIntent(
            context: Context,
            trackerId: Long,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (trackerId != -1L) {
                    putExtra(MainActivity.EXTRA_TRACKER_ID, trackerId)
                }
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildTogglePendingIntent(
            context: Context,
            trackerId: Long,
            occurrenceId: Long,
            receivedStatusId: Long,
            appWidgetId: Int,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, WidgetClickReceiver::class.java).apply {
                action = WidgetClickReceiver.ACTION_TOGGLE
                putExtra(WidgetClickReceiver.EXTRA_TRACKER_ID, trackerId)
                putExtra(WidgetClickReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
                putExtra(WidgetClickReceiver.EXTRA_RECEIVED_STATUS_ID, receivedStatusId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildSkipPendingIntent(
            context: Context,
            trackerId: Long,
            occurrenceId: Long,
            appWidgetId: Int,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, WidgetReasonPickerActivity::class.java).apply {
                putExtra(WidgetReasonPickerActivity.EXTRA_TRACKER_ID, trackerId)
                putExtra(WidgetReasonPickerActivity.EXTRA_OCCURRENCE_ID, occurrenceId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
