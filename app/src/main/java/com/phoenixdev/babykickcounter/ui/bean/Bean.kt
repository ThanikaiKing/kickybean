package com.phoenixdev.babykickcounter.ui.bean

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.res.ResourcesCompat
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.ui.theme.KickColors
import com.phoenixdev.babykickcounter.ui.theme.Kick

/** Each mood has one job in the app (docs/PLAN.md §8). */
enum class BeanPose {
    Idle,      // Today, Welcome
    KickLeft,  // every tap while counting, alternating
    KickRight,
    Cheer,     // ten reached
    Sleepy,    // empty history
    Calm,      // the call sheet: never sad, never worried
}

const val BEAN_ASPECT = 200f / 220f

/** Bean's parts in the board's viewBox (200 × 220), from `<symbol id="bean">`. */
private object BeanPaths {
    private fun parse(d: String): Path = PathParser().parsePathString(d).toPath()

    val body = parse("M98 34 C144 30 172 64 170 104 C169 122 157 129 159 147 C161 174 136 196 100 196 C58 196 30 166 32 120 C34 74 56 37 98 34 Z")
    val curl = parse("M100 35 C93 22 102 11 113 14 C122 17 121 29 111 30 C105 30 104 24 109 22")
    val happyEyeL = parse("M72 111 Q80 100 88 111")
    val happyEyeR = parse("M114 111 Q122 100 130 111")
    val closedEyeL = parse("M72 106 Q80 115 88 106")
    val closedEyeR = parse("M114 106 Q122 115 130 106")
    val smile = parse("M93 127 Q101 136 109 127")
    val openMouth = parse("M91 126 Q101 146 111 126 Z")
    val smallMouth = parse("M96 131 Q101 134 106 131")
}

private enum class Eyes { Open, Happy, Closed }
private enum class Mouth { Smile, Open, Small }

/**
 * Bean, the cut-paper jellybean baby. Decorative: it carries no semantics of its own.
 * Size it by width; the height follows the 200 × 220 viewBox.
 */
@Composable
fun Bean(pose: BeanPose, modifier: Modifier = Modifier) {
    val colors = Kick.colors
    val context = LocalContext.current
    val zFace: Typeface? = remember { runCatching { ResourcesCompat.getFont(context, R.font.chillax_semibold) }.getOrNull() }
    val kickSpring = spring<Float>(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)
    val kickL by animateFloatAsState(if (pose == BeanPose.KickLeft) 50f else 0f, kickSpring, label = "kickL")
    val kickR by animateFloatAsState(if (pose == BeanPose.KickRight) -50f else 0f, kickSpring, label = "kickR")

    val eyes = when (pose) {
        BeanPose.Idle, BeanPose.Calm -> Eyes.Open
        BeanPose.KickLeft, BeanPose.KickRight, BeanPose.Cheer -> Eyes.Happy
        BeanPose.Sleepy -> Eyes.Closed
    }
    val mouth = when (pose) {
        BeanPose.Cheer -> Mouth.Open
        BeanPose.Sleepy, BeanPose.Calm -> Mouth.Small
        else -> Mouth.Smile
    }
    val armsUp = pose == BeanPose.Cheer
    val sleepy = pose == BeanPose.Sleepy

    val shadowPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.ink.copy(alpha = 0.16f).toArgb()
            maskFilter = BlurMaskFilter(7f, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val zPaint = remember(zFace) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.muted.toArgb()
            typeface = zFace ?: Typeface.DEFAULT_BOLD
        }
    }

    Canvas(modifier.aspectRatio(BEAN_ASPECT)) {
        val s = size.width / 200f
        withTransform({ scale(s, s, pivot = Offset.Zero) }) {
            drawShadow(shadowPaint, armsUp, kickL, kickR)
            drawArms(colors, armsUp)
            drawPath(BeanPaths.body, colors.blush)
            // A hairline where the scissors cut, lit from the top left.
            drawPath(BeanPaths.body, colors.ink.copy(alpha = 0.14f), style = Stroke(width = 1.2f))
            foot(colors.blushDeep, cx = 76f, pivot = Offset(96f, 160f), angle = kickL)
            foot(colors.blushDeep, cx = 124f, pivot = Offset(104f, 160f), angle = kickR)
            ellipse(colors.blushHi, 72f, 72f, 17f, 8f, -38f)
            inkStroke(BeanPaths.curl, 4f)
            drawEyes(colors, eyes)
            ellipse(colors.coral, 66f, 128f, 10f, 6f, alpha = 0.45f)
            ellipse(colors.coral, 136f, 128f, 10f, 6f, alpha = 0.45f)
            when (mouth) {
                Mouth.Smile -> inkStroke(BeanPaths.smile, 3.5f)
                Mouth.Open -> drawPath(BeanPaths.openMouth, colors.ink)
                Mouth.Small -> inkStroke(BeanPaths.smallMouth, 3.5f)
            }
            if (sleepy) {
                drawIntoCanvas { canvas ->
                    zPaint.textSize = 24f
                    canvas.nativeCanvas.drawText("z", 150f, 56f, zPaint)
                    zPaint.textSize = 17f
                    canvas.nativeCanvas.drawText("z", 170f, 34f, zPaint)
                }
            }
        }
    }
}

private fun DrawScope.drawShadow(paint: Paint, armsUp: Boolean, kickL: Float, kickR: Float) {
    // Light from the top left: the shadow falls down and to the right.
    translate(3f, 6f) {
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.drawPath(BeanPaths.body.asAndroidPath(), paint)
            fun oval(cx: Float, cy: Float, rx: Float, ry: Float, deg: Float, pivot: Offset = Offset(cx, cy)) {
                native.save()
                native.rotate(deg, pivot.x, pivot.y)
                native.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, paint)
                native.restore()
            }
            oval(76f, 204f, 18f, 11f, kickL, Offset(96f, 160f))
            oval(124f, 204f, 18f, 11f, kickR, Offset(104f, 160f))
            if (armsUp) {
                oval(34f, 90f, 10f, 16f, -28f)
                oval(168f, 88f, 10f, 16f, 28f)
            } else {
                oval(38f, 148f, 10f, 15f, 24f)
                oval(164f, 150f, 10f, 15f, -24f)
            }
        }
    }
}

private fun DrawScope.drawArms(colors: KickColors, up: Boolean) {
    if (up) {
        ellipse(colors.blushDeep, 34f, 90f, 10f, 16f, -28f)
        ellipse(colors.blushDeep, 168f, 88f, 10f, 16f, 28f)
    } else {
        ellipse(colors.blushDeep, 38f, 148f, 10f, 15f, 24f)
        ellipse(colors.blushDeep, 164f, 150f, 10f, 15f, -24f)
    }
}

private fun DrawScope.drawEyes(colors: KickColors, eyes: Eyes) {
    when (eyes) {
        Eyes.Open -> {
            drawCircle(colors.ink, 6f, Offset(80f, 108f))
            drawCircle(colors.ink, 6f, Offset(122f, 108f))
            drawCircle(colors.card, 1.8f, Offset(82f, 105.5f))
            drawCircle(colors.card, 1.8f, Offset(124f, 105.5f))
        }
        Eyes.Happy -> {
            inkStroke(BeanPaths.happyEyeL, 4f)
            inkStroke(BeanPaths.happyEyeR, 4f)
        }
        Eyes.Closed -> {
            inkStroke(BeanPaths.closedEyeL, 4f)
            inkStroke(BeanPaths.closedEyeR, 4f)
        }
    }
}

private fun DrawScope.foot(color: Color, cx: Float, pivot: Offset, angle: Float) {
    rotate(angle, pivot) { drawOval(color, Offset(cx - 18f, 204f - 11f), Size(36f, 22f)) }
}

private fun DrawScope.ellipse(
    color: Color, cx: Float, cy: Float, rx: Float, ry: Float, degrees: Float = 0f, alpha: Float = 1f,
) {
    rotate(degrees, Offset(cx, cy)) {
        drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), alpha = alpha)
    }
}

private val inkColor = Color(0xFF12161C)

private fun DrawScope.inkStroke(path: Path, width: Float) {
    drawPath(path, inkColor, style = Stroke(width = width, cap = StrokeCap.Round))
}

@Preview(widthDp = 720, heightDp = 200, showBackground = true, backgroundColor = 0xFFF7F5EC)
@Composable
private fun BeanPosesPreview() {
    androidx.compose.foundation.layout.Row {
        BeanPose.entries.forEach {
            Bean(it, Modifier.width(110.dp))
        }
    }
}
