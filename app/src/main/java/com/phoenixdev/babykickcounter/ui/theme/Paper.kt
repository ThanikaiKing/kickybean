package com.phoenixdev.babykickcounter.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.random.Random

/** A 180px tile of warm grain, alpha at most 0.12, generated once and tiled. */
private object Grain {
    private const val TILE = 180

    val brush: ShaderBrush by lazy {
        val random = Random(552_048)
        val pixels = IntArray(TILE * TILE) {
            val alpha = (random.nextFloat() * 0.16f - 0.04f).coerceIn(0f, 0.12f)
            ((alpha * 255).toInt() shl 24) or (0x1A shl 16) or (0x17 shl 8) or 0x12
        }
        val bitmap = Bitmap.createBitmap(pixels, TILE, TILE, Bitmap.Config.ARGB_8888)
        ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
}

/** Fills with [color] and lays grained stock over it, clipped to [shape]. */
fun Modifier.paper(color: Color, shape: Shape = RectangleShape): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val grain = Grain.brush
    onDrawBehind {
        drawOutline(outline, color)
        drawOutline(outline, grain)
    }
}

/** Board's torn edge: 49 offsets (dp) across the top, from `--torn` in board.css. */
private val tornOffsets = floatArrayOf(
    4.0f, 15.0f, 7.5f, 6.5f, 12.8f, 10.4f, 8.0f, 13.0f, 13.1f, 10.5f, 12.2f, 11.6f, 13.8f, 6.9f, 8.5f,
    12.5f, 12.4f, 4.6f, 12.2f, 9.6f, 15.1f, 13.7f, 5.5f, 10.2f, 15.1f, 12.3f, 11.7f, 10.9f, 14.9f, 14.9f,
    8.5f, 8.0f, 14.0f, 8.0f, 5.8f, 7.6f, 9.1f, 7.5f, 15.2f, 10.7f, 12.8f, 14.5f, 4.7f, 7.3f, 10.7f,
    10.1f, 9.1f, 6.3f, 14.9f,
)

/** A shape whose top edge is torn paper; the other three sides are straight. */
object TornTopShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val scale = density.density * 0.8f
        val last = tornOffsets.size - 1
        val path = Path().apply {
            moveTo(0f, tornOffsets[0] * scale)
            for (i in 1..last) lineTo(size.width * i / last, tornOffsets[i] * scale)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        return Outline.Generic(path)
    }
}

/** Lets a child run past its parent's horizontal padding to the screen edges. */
fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    if (!constraints.hasBoundedWidth) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val extra = horizontal.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}
