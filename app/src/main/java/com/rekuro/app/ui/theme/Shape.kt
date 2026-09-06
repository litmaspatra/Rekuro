package com.rekuro.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Bumped up from Material's defaults (roughly 4/8/12/16/28dp) for a calmer,
// less boxy feel -- matches the softer corners in the flat/bordered layout
// direction we settled on.
val RekuroShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
