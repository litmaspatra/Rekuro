package com.rekuro.app.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { LIGHT, DARK, SYSTEM }

data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val accentHex: String = "#C86B4A",
    val backgroundHex: String? = null,
    val showBottomAnimation: Boolean = true
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("rekuro_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<ThemeSettings> = _settings

    fun setMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(mode = mode)
    }

    fun setAccentColor(hex: String) {
        prefs.edit().putString(KEY_ACCENT, hex).apply()
        _settings.value = _settings.value.copy(accentHex = hex)
    }

    fun setBackgroundColor(hex: String?) {
        prefs.edit().apply {
            if (hex == null) remove(KEY_BACKGROUND) else putString(KEY_BACKGROUND, hex)
        }.apply()
        _settings.value = _settings.value.copy(backgroundHex = hex)
    }

    fun setShowBottomAnimation(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BOTTOM_ANIMATION, enabled).apply()
        _settings.value = _settings.value.copy(showBottomAnimation = enabled)
    }

    private fun readFromPrefs(): ThemeSettings {
        val mode = prefs.getString(KEY_MODE, null)?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val accent = prefs.getString(KEY_ACCENT, null) ?: "#C86B4A"
        val background = prefs.getString(KEY_BACKGROUND, null)
        val showAnim = prefs.getBoolean(KEY_BOTTOM_ANIMATION, true)
        return ThemeSettings(mode, accent, background, showAnim)
    }

    companion object {
        private const val KEY_MODE = "theme_mode"
        private const val KEY_ACCENT = "accent_color"
        private const val KEY_BACKGROUND = "background_color"
        private const val KEY_BOTTOM_ANIMATION = "show_bottom_animation"
    }
}
