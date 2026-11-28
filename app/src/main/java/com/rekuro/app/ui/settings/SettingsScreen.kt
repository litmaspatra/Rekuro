package com.rekuro.app.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rekuro.app.R
import com.rekuro.app.settings.AppLanguage
import com.rekuro.app.settings.LocaleManager
import com.rekuro.app.settings.ThemeMode
import com.rekuro.app.ui.home.parseColor

private val MODE_OPTIONS = listOf(
    ThemeMode.SYSTEM to "theme_follow_system",
    ThemeMode.LIGHT to "theme_light",
    ThemeMode.DARK to "theme_dark"
)

private val ACCENT_OPTIONS = listOf(
    "#C86B4A" to "Clay (default)",
    "#4CAF50" to "Green",
    "#2196F3" to "Blue",
    "#9C27B0" to "Purple",
    "#FF9800" to "Orange",
    "#C0392B" to "Red",
    "#00897B" to "Teal",
    "#3949AB" to "Indigo",
    "#D81B60" to "Pink",
    "#F9A825" to "Gold"
)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var importMessage by remember {
        mutableStateOf<String?>(null)
    }

// Read resource strings through Compose instead of context.getString()
// to avoid Compose lint warnings.
    val importSuccessFormat =
        stringResource(R.string.settings_import_success)

    val importFailedMessage =
        stringResource(R.string.settings_import_failed)

    val saveBackupChooser =
        stringResource(R.string.settings_save_backup_chooser)

    val importLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                viewModel.importBackup(context, uri) { result ->
                    importMessage = if (result.success) {
                        String.format(
                            importSuccessFormat,
                            result.trackersImported
                        )
                    } else {
                        result.errorMessage ?: importFailedMessage
                    }
                }
            }
        }

    var currentLanguage by remember {
        mutableStateOf(LocaleManager.currentLanguage(context))
    }

    var languageAwaitingRestart by remember { mutableStateOf<AppLanguage?>(null) }
    var showAccentPicker by remember { mutableStateOf(false) }
    var showBackgroundPicker by remember { mutableStateOf(false) }

    var useCustomBg by remember(settings.backgroundHex) {
        mutableStateOf(settings.backgroundHex != null)
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            TextButton(
                onClick = onBack
            ) {
                Text("‹ ${stringResource(R.string.nav_back)}")
            }

            Text(
                text = stringResource(R.string.settings_appearance),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // ---------------------------------------------------------
            // THEME
            // ---------------------------------------------------------

            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleSmall
            )

            MODE_OPTIONS.forEach { (mode, labelKey) ->

                val label = when (labelKey) {
                    "theme_follow_system" ->
                        stringResource(R.string.theme_follow_system)

                    "theme_light" ->
                        stringResource(R.string.theme_light)

                    else ->
                        stringResource(R.string.theme_dark)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        viewModel.setMode(mode)
                    }
                ) {
                    RadioButton(
                        selected = settings.mode == mode,
                        onClick = {
                            viewModel.setMode(mode)
                        }
                    )

                    Text(text = label)
                }
            }

            // ---------------------------------------------------------
            // LANGUAGE
            // ---------------------------------------------------------

            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(
                    top = 20.dp,
                    bottom = 8.dp
                )
            )

            AppLanguage.entries.forEach { lang ->

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        if (lang != currentLanguage) {
                            LocaleManager.setLanguage(context, lang)
                            currentLanguage = lang
                            languageAwaitingRestart = lang
                        }
                    }
                ) {
                    RadioButton(
                        selected = currentLanguage == lang,
                        onClick = {
                            if (lang != currentLanguage) {
                                LocaleManager.setLanguage(context, lang)
                                currentLanguage = lang
                                languageAwaitingRestart = lang
                            }
                        }
                    )

                    Text(text = lang.label)
                }
            }

            // ---------------------------------------------------------
            // ACCENT COLOR
            // ---------------------------------------------------------

            Text(
                text = stringResource(R.string.settings_accent_color),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(
                    top = 20.dp,
                    bottom = 8.dp
                )
            )

            Text(
                text = stringResource(R.string.settings_accent_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ACCENT_OPTIONS.forEach { (hex, _) ->
                    val isApplied =
                        settings.accentHex.equals(hex, ignoreCase = true)

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(parseColor(hex))
                            .clickable {
                                viewModel.setAccentColor(hex)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isApplied) {
                            Text(
                                text = "✓",
                                color = Color.White
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showAccentPicker = true },
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(stringResource(R.string.settings_pick_color))
            }

            // ---------------------------------------------------------
            // BACKGROUND COLOR
            // ---------------------------------------------------------

            Text(
                text = stringResource(R.string.settings_background_color),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(
                    top = 20.dp,
                    bottom = 8.dp
                )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = useCustomBg,
                    onCheckedChange = { checked ->
                        useCustomBg = checked

                        if (!checked) {
                            viewModel.setBackgroundColor(null)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
                        uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                        uncheckedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                )

                Text(
                    text = stringResource(
                        R.string.settings_use_custom_background
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Text(
                text = stringResource(R.string.settings_background_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (useCustomBg) {

                OutlinedButton(
                    onClick = { showBackgroundPicker = true },
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(stringResource(R.string.settings_pick_color))
                }
            }

            // ---------------------------------------------------------
            // BOTTOM ANIMATION
            // ---------------------------------------------------------

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 20.dp)
            ) {
                Switch(
                    checked = settings.showBottomAnimation,
                    onCheckedChange = { viewModel.setShowBottomAnimation(it) },
                    colors = SwitchDefaults.colors(
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
                        uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                        uncheckedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                )
                Text(
                    text = "Bottom tracker animation",
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Text(
                text = "Show the small pixel character along the bottom of the home screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            // ---------------------------------------------------------
            // BACKUP
            // ---------------------------------------------------------

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 24.dp)
            )

            Text(
                text = stringResource(R.string.settings_backup),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                text = "Everything -- every tracker, every entry, every reason -- lives only on this device. Export a backup periodically and keep it somewhere safe (Drive, email to yourself); importing it (even on a fresh install) restores everything without touching what's already here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = {
                        viewModel.exportBackup(context) { intent ->
                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    saveBackupChooser
                                )
                            )
                        }
                    }
                ) {
                    Text(
                        text = stringResource(
                            R.string.settings_export_backup
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        importLauncher.launch(
                            arrayOf(
                                "application/json",
                                "*/*"
                            )
                        )
                    }
                ) {
                    Text(
                        text = stringResource(
                            R.string.settings_import_backup
                        )
                    )
                }
            }

            importMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }


            HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))

            Text(
                text = "App updates",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Check GitHub releases for a newer version of Rekuro.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { viewModel.checkForUpdates(context) },
                    enabled = !updateState.isChecking && !updateState.isDownloading
                ) {
                    Text(if (updateState.isChecking) "Checking..." else "Check for updates")
                }
                if (updateState.availableUpdate != null) {
                    Button(
                        onClick = {
                            viewModel.downloadAndInstallUpdate(context) { intent ->
                                context.startActivity(intent)
                            }
                        },
                        enabled = !updateState.isDownloading
                    ) {
                        Text(if (updateState.isDownloading) "Downloading..." else "Download & install")
                    }
                }
            }
            if (updateState.isDownloading) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { updateState.downloadProgress },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                )
            }
            updateState.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            updateState.availableUpdate?.releaseNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))

            Text(
                text = stringResource(R.string.settings_data_retention),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.settings_data_retention_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )
            OutlinedButton(onClick = onOpenAbout) {
                Text(stringResource(R.string.settings_about))
            }
        }
    }

    if (showAccentPicker) {
        HslColorPickerDialog(
            title = stringResource(R.string.settings_accent_color),
            initialHex = settings.accentHex,
            onDismiss = { showAccentPicker = false },
            onColorSelected = { hex ->
                viewModel.setAccentColor(hex)
                showAccentPicker = false
            }
        )
    }

    if (showBackgroundPicker) {
        HslColorPickerDialog(
            title = stringResource(R.string.settings_background_color),
            initialHex = settings.backgroundHex ?: "#FAF6EF",
            onDismiss = { showBackgroundPicker = false },
            onColorSelected = { hex ->
                useCustomBg = true
                viewModel.setBackgroundColor(hex)
                showBackgroundPicker = false
            }
        )
    }

    languageAwaitingRestart?.let { language ->
        AlertDialog(
            onDismissRequest = { languageAwaitingRestart = null },
            title = { Text(stringResource(R.string.settings_restart_title)) },
            text = {
                Text(stringResource(R.string.settings_language_restart_message, language.label))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        languageAwaitingRestart = null
                        context.findActivity()?.recreate()
                    }
                ) {
                    Text(stringResource(R.string.settings_restart_now))
                }
            },
            dismissButton = {
                TextButton(onClick = { languageAwaitingRestart = null }) {
                    Text(stringResource(R.string.settings_later))
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
