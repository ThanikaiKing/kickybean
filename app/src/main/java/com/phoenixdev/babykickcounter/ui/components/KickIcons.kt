package com.phoenixdev.babykickcounter.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The board's 24px icon set (`<symbol id="i-…">`), as ImageVectors tinted by `Icon`. */
object KickIcons {
    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0"

    private fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float) =
        "M${cx - rx},$cy a$rx,$ry 0 1,0 ${2 * rx},0 a$rx,$ry 0 1,0 ${-2 * rx},0"

    private fun stroked(name: String, width: Float, vararg paths: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun filled(name: String, vararg paths: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { addPath(pathData = addPathNodes(it), fill = SolidColor(Color.Black)) }
        }.build()

    val Today = stroked("today", 2f, "M4 11 12 4l8 7v9H4z")
    val History = stroked("history", 2.4f, "M6 20v-8M12 20V5M18 20v-6")
    val Settings = stroked(
        "settings", 2f,
        "M4 7h9M19 7h1M4 17h3M13 17h7", circle(16f, 7f, 2.5f), circle(10f, 17f, 2.5f),
    )
    val Close = stroked("close", 2.2f, "M6 6l12 12M18 6 6 18")
    val Back = stroked("back", 2.2f, "M15 5l-7 7 7 7")
    val Chevron = stroked("chevron", 2f, "M9 5l7 7-7 7")
    val Undo = stroked("undo", 2f, "M9 5 4 10l5 5M4 10h10a5 5 0 0 1 0 10h-3")
    val Pause = stroked("pause", 2.4f, "M9 5v14M15 5v14")
    val Play = stroked("play", 2.2f, "M8 5.5v13l10.5-6.5z")
    val Phone = stroked(
        "phone", 2f,
        "M5 3h4l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v4a2 2 0 0 1-2 2A17 17 0 0 1 3 5a2 2 0 0 1 2-2z",
    )
    val Share = stroked("share", 2f, "M12 15V3M7 8l5-5 5 5M5 13v7h14v-7")
    val Alert = stroked("alert", 2f, circle(12f, 12f, 9f), "M12 7.5v5.5M12 16.5v.01")
    val Foot = filled(
        "foot",
        ellipse(12f, 15.5f, 5f, 6.5f), circle(7.6f, 6.6f, 1.9f), circle(12f, 4.6f, 2.1f), circle(16.4f, 6.6f, 1.9f),
    )
}
