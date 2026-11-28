package com.rekuro.app.widget

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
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
import com.rekuro.app.RekuroApplication
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.settings.LocaleManager
import com.rekuro.app.ui.home.parseColor
import com.rekuro.app.ui.theme.RekuroTheme
import kotlinx.coroutines.launch

class WidgetReasonPickerActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as RekuroApplication

        val trackerId = intent.getLongExtra(EXTRA_TRACKER_ID, -1L)
        val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)

        if (trackerId == -1L || occurrenceId == -1L) {
            finish()
            return
        }

        val today = EntryRepository.todayInDeviceZone()

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            RekuroTheme(
                themeMode = settings.mode,
                accentColor = parseColor(settings.accentHex),
                backgroundColor = settings.backgroundHex?.let { parseColor(it) }
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val tracker by app.trackerRepository.observeTracker(trackerId)
                        .collectAsStateWithLifecycle(initialValue = null)
                    val todayEntries by app.entryRepository.observeEntriesForTrackerOnDate(trackerId, today)
                        .collectAsStateWithLifecycle(initialValue = emptyList())
                    val current = tracker
                    val existingEntry = todayEntries.firstOrNull { it.occurrenceId == occurrenceId }

                    Scaffold { padding ->
                        Column(modifier = Modifier.padding(padding).padding(20.dp)) {
                            if (current == null) return@Column

                            val occurrence = current.occurrences.firstOrNull { it.id == occurrenceId }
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
                                        date = today,
                                        statusId = skipStatus.id,
                                        reasonId = reasonId
                                    )
                                    WidgetRefresher.refreshAll(this@WidgetReasonPickerActivity)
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

                            if (existingEntry != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Text(
                                    "Clear today's status",
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            lifecycleScope.launch {
                                                app.entryRepository.clearEntry(existingEntry)
                                                WidgetRefresher.refreshAll(this@WidgetReasonPickerActivity)
                                                finish()
                                            }
                                        }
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
