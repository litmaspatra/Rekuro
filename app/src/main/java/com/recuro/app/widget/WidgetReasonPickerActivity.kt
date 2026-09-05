package com.recuro.app.widget

import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.recuro.app.RecuroApplication
import com.recuro.app.data.repository.EntryRepository
import com.recuro.app.ui.theme.RecuroTheme
import kotlinx.coroutines.launch

/**
 * Tapping "Skip" on the widget opens this instead of the full app -- a
 * minimal screen just for picking why, since a reason picker genuinely can't
 * be shown inline inside a RemoteViews widget. Picking anything (including
 * "No reason") records the entry and returns immediately.
 */
class WidgetReasonPickerActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as RecuroApplication

        val trackerId = intent.getLongExtra(EXTRA_TRACKER_ID, -1L)
        val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)

        if (trackerId == -1L || occurrenceId == -1L) {
            finish()
            return
        }

        setContent {
            RecuroTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val tracker by app.trackerRepository.observeTracker(trackerId).collectAsStateWithLifecycle(initialValue = null)
                    val current = tracker

                    Scaffold { padding ->
                        Column(modifier = Modifier.padding(padding).padding(20.dp)) {
                            if (current == null) return@Column

                            val occurrence = current.occurrences.firstOrNull { it.id == occurrenceId }
                            // Prefer a status actually named "Skipped" (the
                            // user's own choice) over the tracker's generic
                            // default status (e.g. "Vendor Missed" for Tiffin,
                            // which means something different -- the vendor's
                            // fault, not the user's). Falls back to the
                            // default for tracker types with no such status
                            // (Milk, Maid, generic templates).
                            val skipStatus = current.statuses.firstOrNull { it.name.equals("Skipped", ignoreCase = true) }
                                ?: current.defaultStatus

                            Text(
                                "Skip ${occurrence?.label ?: ""}?",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )

                            if (skipStatus == null) {
                                Text("This tracker has no skip status configured.")
                                return@Column
                            }

                            fun recordAndClose(reasonId: Long?) {
                                lifecycleScope.launch {
                                    app.entryRepository.recordEntry(
                                        trackerId = trackerId,
                                        occurrenceId = occurrenceId,
                                        date = EntryRepository.todayInDeviceZone(),
                                        statusId = skipStatus.id,
                                        reasonId = reasonId
                                    )
                                    if (appWidgetId != -1) {
                                        val views = RecuroWidgetProvider.buildViews(this@WidgetReasonPickerActivity, appWidgetId)
                                        AppWidgetManager.getInstance(this@WidgetReasonPickerActivity).updateAppWidget(appWidgetId, views)
                                    }
                                    finish()
                                }
                            }

                            Text(
                                "No specific reason",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { recordAndClose(null) }
                                    .padding(vertical = 14.dp)
                            )
                            current.reasons.sortedBy { it.sortOrder }.forEach { reason ->
                                Text(
                                    reason.text,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { recordAndClose(reason.id) }
                                        .padding(vertical = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_TRACKER_ID = "trackerId"
        const val EXTRA_OCCURRENCE_ID = "occurrenceId"
    }
}