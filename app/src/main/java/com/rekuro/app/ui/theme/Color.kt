package com.rekuro.app.ui.theme

import androidx.compose.ui.graphics.Color

// Warm, cream-based palette -- deliberately not stark white/black or Material's
// generated tonal scheme. This is the app's own "chrome" palette; a tracker's
// individual accent color (picked at creation) is layered on top of this for
// that tracker's own calendar dots/summary, never replaces it.

// -- Light --
val LightBackground = Color(0xFFFAF6EF)      // warm cream page background
val LightSurfaceVariant = Color(0xFFF0EADC)  // one step deeper, for the rare real card (day sheet)
val LightBorder = Color(0xFFE5DDCC)          // hairline
val LightOnBackground = Color(0xFF2B271E)    // warm near-black text
val LightOnSurfaceVariant = Color(0xFF8A8272) // muted secondary text

val ClayPrimary = Color(0xFFC86B4A)          // the one accent color for app chrome (buttons, FAB, links)
val ClayOnPrimary = Color(0xFFFFFFFF)
val ClayPrimaryContainer = Color(0xFFF3DBCF)
val ClayOnPrimaryContainer = Color(0xFF7A3D26)

val ErrorRed = Color(0xFFC0392B)             // muted, not neon

// -- Dark --
val DarkBackground = Color(0xFF1E1B16)
val DarkSurfaceVariant = Color(0xFF2A251E)
val DarkBorder = Color(0xFF3A342B)
val DarkOnBackground = Color(0xFFEDE7DA)
val DarkOnSurfaceVariant = Color(0xFFA79E8C)

val ClayPrimaryDark = Color(0xFFE08A64)
val ClayOnPrimaryDark = Color(0xFF2B1208)
val ClayPrimaryContainerDark = Color(0xFF4A2A1A)
val ClayOnPrimaryContainerDark = Color(0xFFF3DBCF)
