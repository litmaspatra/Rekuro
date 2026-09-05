package com.recuro.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.recuro.app.settings.ThemeMode

/** Simple luminance check to pick a legible white/near-black text color
 *  against an arbitrary user-chosen accent. */
private fun contrastingOn(color: Color): Color {
    val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return if (luminance > 0.6f) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)
}

/**
 * Accepts an explicit themeMode (Light/Dark/System, PRD section 17) and an
 * arbitrary user-chosen accent color, deriving contrasting "on" colors and a
 * container tint from it rather than needing a hand-picked palette per accent.
 */
@Composable
fun RecuroTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: Color = ClayPrimary,
    backgroundColor: Color? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val onAccent = contrastingOn(accentColor)
    val accentContainer = if (darkTheme) lerp(accentColor, Color.Black, 0.5f) else lerp(accentColor, Color.White, 0.75f)
    val onAccentContainer = if (darkTheme) lerp(accentColor, Color.White, 0.7f) else lerp(accentColor, Color.Black, 0.55f)

    val bg = backgroundColor ?: if (darkTheme) DarkBackground else LightBackground
    val onBg = backgroundColor?.let { contrastingOn(it) } ?: if (darkTheme) DarkOnBackground else LightOnBackground
    val surfaceVariant = backgroundColor?.let {
        lerp(it, if (darkTheme) Color.Black else Color.White, 0.12f)
    } ?: if (darkTheme) DarkSurfaceVariant else LightSurfaceVariant
    val onSurfaceVariant = backgroundColor?.let {
        lerp(onBg, it, 0.35f)
    } ?: if (darkTheme) DarkOnSurfaceVariant else LightOnSurfaceVariant
    val outline = backgroundColor?.let {
        lerp(it, if (darkTheme) Color.White else Color.Black, 0.15f)
    } ?: if (darkTheme) DarkBorder else LightBorder

    val colors = if (darkTheme) {
        darkColorScheme(
            primary = accentColor, onPrimary = onAccent,
            primaryContainer = accentContainer, onPrimaryContainer = onAccentContainer,
            background = bg, onBackground = onBg, surface = bg, onSurface = onBg,
            surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
            outline = outline, error = ErrorRed
        )
    } else {
        lightColorScheme(
            primary = accentColor, onPrimary = onAccent,
            primaryContainer = accentContainer, onPrimaryContainer = onAccentContainer,
            background = bg, onBackground = onBg, surface = bg, onSurface = onBg,
            surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
            outline = outline, error = ErrorRed
        )
    }

    MaterialTheme(colorScheme = colors, typography = RecuroTypography, shapes = RecuroShapes, content = content)
}
