package com.recuro.app.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.recuro.app.R
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HslColor(
    val hue: Float,
    val saturation: Float,
    val lightness: Float
)

@Composable
internal fun HslColorPickerDialog(
    title: String,
    initialHex: String,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit
) {
    var hsl by remember(initialHex) { mutableStateOf(hexToHsl(initialHex)) }
    var hexInput by remember(initialHex) {
        mutableStateOf(normalizedHex(initialHex) ?: "#C86B4A")
    }
    val selectedColor = hslToColor(hsl)
    fun updateHsl(value: HslColor) {
        hsl = value
        hexInput = colorToHex(hslToColor(value))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HslColorWheel(
                    hsl = hsl,
                    onHueAndSaturationChange = { hue, saturation ->
                        updateHsl(hsl.copy(hue = hue, saturation = saturation))
                    },
                    modifier = Modifier
                        .size(220.dp)
                        .align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(selectedColor, CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { value ->
                            hexInput = value.take(7)
                            normalizedHex(hexInput)?.let { hsl = hexToHsl(it) }
                        },
                        label = { Text(stringResource(R.string.settings_hex_hint)) },
                        singleLine = true,
                        isError = normalizedHex(hexInput) == null,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .weight(1f)
                    )
                }

                HslSlider(
                    label = "H",
                    value = hsl.hue,
                    valueRange = 0f..360f,
                    suffix = "°",
                    onValueChange = { updateHsl(hsl.copy(hue = it)) }
                )
                HslSlider(
                    label = "S",
                    value = hsl.saturation * 100f,
                    valueRange = 0f..100f,
                    suffix = "%",
                    onValueChange = { updateHsl(hsl.copy(saturation = it / 100f)) }
                )
                HslSlider(
                    label = "L",
                    value = hsl.lightness * 100f,
                    valueRange = 0f..100f,
                    suffix = "%",
                    onValueChange = { updateHsl(hsl.copy(lightness = it / 100f)) }
                )
            }
        },
        confirmButton = {
            val validHex = normalizedHex(hexInput)
            TextButton(
                onClick = { validHex?.let(onColorSelected) },
                enabled = validHex != null
            ) {
                Text(stringResource(R.string.settings_apply_color))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun HslColorWheel(
    hsl: HslColor,
    onHueAndSaturationChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.pointerInput(hsl.lightness) {
            awaitEachGesture {
                val down = awaitFirstDown()
                fun update(position: Offset) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = min(size.width, size.height) / 2f - 10.dp.toPx()
                    val dx = position.x - center.x
                    val dy = position.y - center.y
                    val hue = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                    val saturation = (hypot(dx, dy) / radius).coerceIn(0f, 1f)
                    onHueAndSaturationChange(hue, saturation)
                }

                update(down.position)
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: break
                    update(change.position)
                    change.consume()
                } while (change.pressed)
            }
        }
    ) {
        val center = this.center
        val radius = size.minDimension / 2f - 10.dp.toPx()
        val centerGray = hslToColor(HslColor(0f, 0f, hsl.lightness))
        val strokeWidth = max(2f, radius * PI.toFloat() / 150f)

        for (degree in 0 until 360 step 2) {
            val angle = degree * PI.toFloat() / 180f
            val end = center + Offset(cos(angle) * radius, sin(angle) * radius)
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        centerGray,
                        hslToColor(HslColor(degree.toFloat(), 1f, hsl.lightness))
                    ),
                    start = center,
                    end = end
                ),
                start = center,
                end = end,
                strokeWidth = strokeWidth
            )
        }

        val markerAngle = hsl.hue * PI.toFloat() / 180f
        val marker = center + Offset(
            cos(markerAngle) * radius * hsl.saturation,
            sin(markerAngle) * radius * hsl.saturation
        )
        drawCircle(Color.Black.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = marker)
        drawCircle(hslToColor(hsl), radius = 8.dp.toPx(), center = marker)
        drawCircle(
            Color.White,
            radius = 9.dp.toPx(),
            center = marker,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun HslSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    suffix: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text("$label  ${value.roundToInt()}$suffix", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun hexToHsl(hex: String): HslColor {
    val argb = runCatching { android.graphics.Color.parseColor(hex) }
        .getOrDefault(android.graphics.Color.rgb(200, 107, 74))
    val r = android.graphics.Color.red(argb) / 255f
    val g = android.graphics.Color.green(argb) / 255f
    val b = android.graphics.Color.blue(argb) / 255f
    val maximum = max(r, max(g, b))
    val minimum = min(r, min(g, b))
    val delta = maximum - minimum
    val lightness = (maximum + minimum) / 2f
    val saturation = if (delta == 0f) 0f else delta / (1f - abs(2f * lightness - 1f))
    val hue = when {
        delta == 0f -> 0f
        maximum == r -> 60f * (((g - b) / delta) % 6f)
        maximum == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    return HslColor((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), lightness)
}

private fun hslToColor(hsl: HslColor): Color {
    val hue = ((hsl.hue % 360f) + 360f) % 360f
    val saturation = hsl.saturation.coerceIn(0f, 1f)
    val lightness = hsl.lightness.coerceIn(0f, 1f)
    val chroma = (1f - abs(2f * lightness - 1f)) * saturation
    val x = chroma * (1f - abs((hue / 60f) % 2f - 1f))
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(chroma, x, 0f)
        hue < 120f -> Triple(x, chroma, 0f)
        hue < 180f -> Triple(0f, chroma, x)
        hue < 240f -> Triple(0f, x, chroma)
        hue < 300f -> Triple(x, 0f, chroma)
        else -> Triple(chroma, 0f, x)
    }
    val match = lightness - chroma / 2f
    return Color(r1 + match, g1 + match, b1 + match)
}

private fun colorToHex(color: Color): String =
    String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF)

private fun normalizedHex(value: String): String? = value.trim()
    .takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }
    ?.uppercase(Locale.US)
