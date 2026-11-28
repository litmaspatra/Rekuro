package com.rekuro.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rekuro.app.settings.LocaleManager
import com.rekuro.app.ui.RekuroNavHost
import com.rekuro.app.ui.home.parseColor
import com.rekuro.app.ui.theme.RekuroTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val deepLinkTrackerId = MutableStateFlow<Long?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrapContext(newBase))
    }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.rekuro.app.widget.MidnightWidgetReceiver.schedule(this)
        val app = application as RekuroApplication

        extractTrackerId(intent)?.let { deepLinkTrackerId.value = it }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()
            val requestedTrackerId by deepLinkTrackerId.collectAsStateWithLifecycle()

            val animatedAccent by animateColorAsState(
                targetValue = parseColor(settings.accentHex),
                animationSpec = tween(durationMillis = 350),
                label = "accentColorAnim"
            )

            RekuroTheme(
                themeMode = settings.mode,
                accentColor = animatedAccent,
                backgroundColor = settings.backgroundHex?.let { parseColor(it) }
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RekuroNavHost(
                        app = app,
                        deepLinkTrackerId = requestedTrackerId,
                        onDeepLinkConsumed = { deepLinkTrackerId.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTrackerId(intent)?.let { deepLinkTrackerId.value = it }
    }

    private fun extractTrackerId(intent: Intent?): Long? {
        val id = intent?.getLongExtra(EXTRA_TRACKER_ID, -1L) ?: -1L
        return if (id != -1L) id else null
    }

    companion object {
        const val EXTRA_TRACKER_ID = "extra_tracker_id"
    }
}
