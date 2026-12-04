package com.phoenixdev.babykickcounter.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Nothing is square.
val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
val CardShape = RoundedCornerShape(24.dp)
val StockShape = RoundedCornerShape(16.dp)
val InputShape = RoundedCornerShape(14.dp)
val PillShape = RoundedCornerShape(percent = 50)

val KickShapes = Shapes(
    extraSmall = InputShape,
    small = InputShape,
    medium = StockShape,
    large = CardShape,
    extraLarge = RoundedCornerShape(32.dp),
)
