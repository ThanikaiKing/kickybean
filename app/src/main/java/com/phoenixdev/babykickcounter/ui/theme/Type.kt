package com.phoenixdev.babykickcounter.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.phoenixdev.babykickcounter.R

/** Chillax by the Indian Type Foundry (Fontshare, ITF Free Font License), 500 and 600. */
val Chillax = FontFamily(
    Font(R.font.chillax_medium, FontWeight.Medium),
    Font(R.font.chillax_semibold, FontWeight.SemiBold),
)

private fun style(size: Int, weight: FontWeight, line: Double? = null, tracking: Double = 0.0) = TextStyle(
    fontFamily = Chillax,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line?.let { (size * it).sp } ?: (size * 1.5).sp,
    letterSpacing = tracking.em,
)

/** The count: 88sp, tabular figures, tight tracking. */
val CountStyle = style(88, FontWeight.SemiBold, line = 0.95, tracking = -0.04)
    .copy(fontFeatureSettings = "tnum")

/** Timers and numbers that tick. */
val TimerStyle = style(23, FontWeight.SemiBold, line = 1.2).copy(fontFeatureSettings = "tnum")

val Typography = Typography(
    displayLarge = CountStyle,
    displayMedium = style(40, FontWeight.SemiBold, line = 1.05, tracking = -0.03),
    displaySmall = style(34, FontWeight.SemiBold, line = 1.08, tracking = -0.03),
    headlineLarge = style(32, FontWeight.SemiBold, line = 1.08, tracking = -0.03),
    headlineMedium = style(28, FontWeight.SemiBold, line = 1.08, tracking = -0.03), // screen head
    headlineSmall = style(24, FontWeight.SemiBold, line = 1.12, tracking = -0.02),
    titleLarge = style(23, FontWeight.SemiBold, line = 1.2),                       // title / timer
    titleMedium = style(19, FontWeight.SemiBold, line = 1.3, tracking = -0.01),    // app bar title
    titleSmall = style(16, FontWeight.SemiBold),
    bodyLarge = style(16, FontWeight.Medium),                                      // body, never smaller
    bodyMedium = style(16, FontWeight.Medium),
    bodySmall = style(14, FontWeight.Medium, line = 1.45),                         // captions
    labelLarge = style(16, FontWeight.SemiBold, line = 1.25),                      // buttons
    labelMedium = style(14, FontWeight.Medium, line = 1.4),                        // labels, sentence case
    labelSmall = style(12, FontWeight.Medium, line = 1.4),                         // chart axis only
)
