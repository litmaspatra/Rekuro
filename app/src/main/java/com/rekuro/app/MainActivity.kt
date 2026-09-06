package com.rekuro.app

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rekuro.app.ui.RekuroNavHost
import com.rekuro.app.ui.home.parseColor
import com.rekuro.app.ui.theme.RekuroTheme
import com.rekuro.app.settings.LocaleManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.wrapContext(newBase))
    }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* No-op either way -- reminders simply won't show if denied, nothing else in
          the app depends on this, so there's nothing to react to here. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.rekuro.app.widget.MidnightWidgetReceiver.schedule(this)
        val app = application as RekuroApplication

        // Only relevant on Android 13+ (POST_NOTIFICATIONS didn't exist as a
        // runtime permission before that). Asked once up front rather than at
        // the exact moment a reminder is first turned on, since by then the
        // user is mid-wizard and a permission dialog would be a jarring
        // interruption -- simply won't fire if they say no, no harm done.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {

            val settings by app.settingsRepository.settings.collectAsStateWithLifecycle()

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
                    RekuroNavHost(app)
                }
            }
        }
    }
}
