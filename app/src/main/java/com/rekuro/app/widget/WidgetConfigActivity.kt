package com.rekuro.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.rekuro.app.RekuroApplication
import com.rekuro.app.settings.LocaleManager
import com.rekuro.app.ui.home.parseColor
import com.rekuro.app.ui.theme.RekuroTheme
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as RekuroApplication

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            RekuroTheme(
                themeMode = settings.mode,
                accentColor = parseColor(settings.accentHex),
                backgroundColor = settings.backgroundHex?.let { parseColor(it) }
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val trackers by app.trackerRepository.observeActiveTrackers()
                        .collectAsStateWithLifecycle(initialValue = emptyList())

                    Scaffold { padding ->
                        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                            Text(
                                "Choose a tracker for this widget",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                trackers.forEach { tracker ->
                                    Text(
                                        "${tracker.tracker.icon}  ${tracker.tracker.name}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onTrackerChosen(tracker.tracker.id) }
                                            .padding(vertical = 14.dp)
                                    )
                                }
                                if (trackers.isEmpty()) {
                                    Text(
                                        "No trackers yet -- create one in the app first, then add the widget.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun onTrackerChosen(trackerId: Long) {
        WidgetPrefs.setTrackerId(this, appWidgetId, trackerId)
        lifecycleScope.launch {
            val views = RekuroWidgetProvider.buildViews(this@WidgetConfigActivity, appWidgetId)
            AppWidgetManager.getInstance(this@WidgetConfigActivity).updateAppWidget(appWidgetId, views)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
        }
    }
}
