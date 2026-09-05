package com.recuro.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

/**
 * Central motion tokens -- deliberately faster than Material's defaults
 * (which tend toward 300ms+). The PRD itself caps animations at 200ms; these
 * stay comfortably under that everywhere they're used.
 *
 * This file only defines the tokens. Applying them to each screen's specific
 * transitions (checkbox selection, month swipe, bottom sheet, tracker switch)
 * is the next pass once the base theme is confirmed.
 */
object RecuroMotion {
    const val DURATION_INSTANT = 100
    const val DURATION_FAST = 150
    const val DURATION_BASE = 200

    /** A quick, decisive ease -- fast out of the gate, settles without bounce or lingering. */
    val SNAP: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}
