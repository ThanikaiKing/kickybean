package com.phoenixdev.babykickcounter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The roles Material's scheme has no slot for. */
@Immutable
data class KickColors(
    val paper: Color = Paper,
    val paper2: Color = Paper2,
    val paper3: Color = Paper3,
    val card: Color = Card,
    val rule: Color = Rule,
    val edge: Color = Edge,
    val ink: Color = Ink,
    val ink2: Color = Ink2,
    val muted: Color = Muted,
    val pear: Color = Pear,
    val pearDeep: Color = PearDeep,
    val coral: Color = Coral,
    val mint: Color = MintDeep,
    val link: Color = Blue,
    val blush: Color = Blush,
    val blushHi: Color = BlushHi,
    val blushDeep: Color = BlushDeep,
    val error: Color = ErrorRed,
    val hill: Color = Hill,
)

val LocalKickColors = staticCompositionLocalOf { KickColors() }

private val HumScheme = lightColorScheme(
    primary = Pear,
    onPrimary = Ink,
    primaryContainer = Pear,
    onPrimaryContainer = Ink,
    secondary = MintDeep,
    onSecondary = Card,
    secondaryContainer = Paper3,
    onSecondaryContainer = Ink,
    tertiary = Blue,
    onTertiary = Card,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Paper2,
    onSurfaceVariant = Ink2,
    surfaceContainerLowest = Card,
    surfaceContainerLow = Card,
    surfaceContainer = Paper2,
    surfaceContainerHigh = Card,
    surfaceContainerHighest = Paper2,
    surfaceTint = Paper,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = Pear,
    outline = Muted,
    outlineVariant = Rule,
    error = ErrorRed,
    onError = Card,
    scrim = Ink,
)

/** Light only for v1.0; a night theme derived from these tokens comes later. */
@Composable
fun BabyKickCounterTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalKickColors provides KickColors()) {
        MaterialTheme(
            colorScheme = HumScheme,
            typography = Typography,
            shapes = KickShapes,
            content = content,
        )
    }
}

object Kick {
    val colors: KickColors
        @Composable get() = LocalKickColors.current
}
