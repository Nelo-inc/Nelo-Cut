package com.nelocut.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Google Pixel / Material You rounded shape hierarchy:
// - 28.dp for panels, player containers, tool dock, and ModalBottomSheet
// - 20.dp for project cards
// - CircleShape used explicitly on buttons, pills, FilterChips, and ExtendedFAB
val NeloShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
