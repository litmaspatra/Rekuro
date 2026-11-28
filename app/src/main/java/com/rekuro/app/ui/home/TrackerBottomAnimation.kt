package com.rekuro.app.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rekuro.app.R
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class SpriteSpec(
    @DrawableRes val frames: List<Int>,
    val frameDelayMs: Long,
    val travelDurationMs: Int
)

private fun spriteForTracker(name: String, icon: String): SpriteSpec? {
    val key = name.trim().lowercase()
    return when {
        "milk" in key || "doodh" in key || icon == "\uD83E\uDD5B" -> SpriteSpec(
            frames = listOf(R.drawable.sprite_milk_0, R.drawable.sprite_milk_1, R.drawable.sprite_milk_2),
            frameDelayMs = 150L,
            travelDurationMs = 7000
        )
        "tiffin" in key || "meal" in key || "lunch" in key || "dinner" in key || "dabba" in key || icon == "\uD83C\uDF71" -> SpriteSpec(
            frames = listOf(R.drawable.sprite_tiffin_0, R.drawable.sprite_tiffin_1, R.drawable.sprite_tiffin_2),
            frameDelayMs = 140L,
            travelDurationMs = 6500
        )
        "maid" in key || "clean" in key || "cook" in key || "sweep" in key || "bai" in key || icon == "\uD83E\uDDF9" -> SpriteSpec(
            frames = listOf(
                R.drawable.sprite_maid_0, R.drawable.sprite_maid_1, R.drawable.sprite_maid_2,
                R.drawable.sprite_maid_3, R.drawable.sprite_maid_4
            ),
            frameDelayMs = 170L,
            travelDurationMs = 11000
        )
        "newspaper" in key || "paper" in key || "news" in key || "akhbar" in key || icon == "\uD83D\uDCF0" -> SpriteSpec(
            frames = listOf(R.drawable.sprite_newspaper_0, R.drawable.sprite_newspaper_1, R.drawable.sprite_newspaper_2),
            frameDelayMs = 150L,
            travelDurationMs = 7000
        )
        ("water" in key && ("can" in key || "jar" in key || "bottle" in key)) || "water" in key || "paani" in key || icon == "\uD83D\uDEB0" -> SpriteSpec(
            frames = listOf(R.drawable.sprite_water_0, R.drawable.sprite_water_1, R.drawable.sprite_water_2),
            frameDelayMs = 140L,
            travelDurationMs = 6500
        )
        "laundry" in key || "iron" in key || "dhobi" in key || "wash" in key || icon == "\uD83E\uDDFA" -> SpriteSpec(
            frames = listOf(
                R.drawable.sprite_laundry_0, R.drawable.sprite_laundry_1, R.drawable.sprite_laundry_2,
                R.drawable.sprite_laundry_3, R.drawable.sprite_laundry_4
            ),
            frameDelayMs = 160L,
            travelDurationMs = 10000
        )
        "garbage" in key || "waste" in key || "trash" in key || "kachra" in key -> SpriteSpec(
            frames = listOf(R.drawable.sprite_garbage_0, R.drawable.sprite_garbage_1, R.drawable.sprite_garbage_2),
            frameDelayMs = 150L,
            travelDurationMs = 7500
        )
        "tuition" in key || "class" in key || "coaching" in key || "school" in key || "study" in key || icon == "\uD83D\uDCDA" -> SpriteSpec(
            frames = listOf(
                R.drawable.sprite_tuition_0, R.drawable.sprite_tuition_1,
                R.drawable.sprite_tuition_2, R.drawable.sprite_tuition_3
            ),
            frameDelayMs = 175L,
            travelDurationMs = 9500
        )
        "tea" in key || "chai" in key || "coffee" in key || "office" in key || "pantry" in key -> SpriteSpec(
            frames = listOf(
                R.drawable.sprite_tea_0, R.drawable.sprite_tea_1, R.drawable.sprite_tea_2,
                R.drawable.sprite_tea_3, R.drawable.sprite_tea_4
            ),
            frameDelayMs = 160L,
            travelDurationMs = 10000
        )
        else -> null
    }
}

@Composable
fun TrackerBottomAnimation(
    trackerName: String,
    trackerIcon: String,
    modifier: Modifier = Modifier
) {
    val spec = remember(trackerName, trackerIcon) { spriteForTracker(trackerName, trackerIcon) }
        ?: return

    var frameIndex by remember(spec) { mutableIntStateOf(0) }
    LaunchedEffect(spec) {
        while (true) {
            delay(spec.frameDelayMs)
            frameIndex = (frameIndex + 1) % spec.frames.size
        }
    }

    val transition = rememberInfiniteTransition(label = "spriteTravel")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = spec.travelDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spriteX"
    )

    val groundColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val spriteHeightDp = 44.dp
        val marginPx = with(density) { 80.dp.toPx() }
        val xOffsetPx = (-marginPx + progress * (containerWidthPx + marginPx * 2f)).roundToInt()

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.BottomCenter)
        ) {
            drawLine(
                color = groundColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
        }

        Image(
            painter = painterResource(id = spec.frames[frameIndex]),
            contentDescription = null,
            contentScale = ContentScale.FillHeight,
            modifier = Modifier
                .height(spriteHeightDp)
                .offset { IntOffset(xOffsetPx, 0) }
        )
    }
}
