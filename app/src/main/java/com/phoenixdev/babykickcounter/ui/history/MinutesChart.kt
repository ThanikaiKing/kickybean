package com.phoenixdev.babykickcounter.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.ui.roundedMinutes
import com.phoenixdev.babykickcounter.ui.shortDateLabel
import com.phoenixdev.babykickcounter.ui.theme.Kick

/** Fourteen days of minutes to ten, today in Ink, with a dashed "usual" line. */
@Composable
fun MinutesChart(days: List<ChartDay>, usualMs: Long?, modifier: Modifier = Modifier) {
    val c = Kick.colors
    val minutes = days.map { d -> d.ms?.let { roundedMinutes(it).coerceAtLeast(1).toFloat() } }
    val usualMin = usualMs?.let { roundedMinutes(it).coerceAtLeast(1).toFloat() }
    val top = maxOf(30f, (minutes.filterNotNull().maxOrNull() ?: 0f) * 1.15f, (usualMin ?: 0f) * 1.3f)

    val counted = minutes.filterNotNull()
    val summary = buildString {
        append("Minutes to reach ten each day for ${days.size} days. ")
        if (counted.isEmpty()) {
            append("No completed counts in this period.")
        } else {
            append("${counted.size} days counted, between ${counted.min().toInt()} and ${counted.max().toInt()} minutes. ")
            minutes.last()?.let { append("Today ${it.toInt()} minutes. ") }
            usualMin?.let { append("Your usual is about ${it.toInt()} minutes.") }
        }
    }

    Column(
        modifier.clearAndSetSemantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Minutes to ten", style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.ink2, modifier = Modifier.weight(1f))
            if (usualMin != null) {
                Canvas(Modifier.width(20.dp).height(2.dp)) {
                    drawLine(c.pearDeep, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
                }
                Text("  Usual, ${usualMin.toInt()} min", style = MaterialTheme.typography.labelMedium, color = c.ink2)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val n = days.size
            val gap = 8.dp.toPx()
            val barW = (size.width - gap * (n - 1)) / n
            val plotTop = 8.dp.toPx()
            val plotH = size.height - plotTop
            minutes.forEachIndexed { i, m ->
                if (m == null) return@forEachIndexed
                val h = (m / top * plotH).coerceAtLeast(3.dp.toPx())
                val x = i * (barW + gap)
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = x, top = size.height - h, right = x + barW, bottom = size.height,
                            topLeftCornerRadius = CornerRadius(6.dp.toPx()),
                            topRightCornerRadius = CornerRadius(6.dp.toPx()),
                            bottomLeftCornerRadius = CornerRadius(2.dp.toPx()),
                            bottomRightCornerRadius = CornerRadius(2.dp.toPx()),
                        ),
                    )
                }
                drawPath(path, if (i == n - 1) c.ink else c.mint)
            }
            // Days with no count get a small tick on the baseline, so gaps read as gaps.
            minutes.forEachIndexed { i, m ->
                if (m != null) return@forEachIndexed
                val x = i * (barW + gap) + barW / 2
                drawCircle(c.edge, 2.dp.toPx(), Offset(x, size.height - 4.dp.toPx()))
            }
            drawLine(c.muted, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            if (usualMin != null) {
                val y = size.height - usualMin / top * plotH
                drawLine(
                    c.pearDeep, Offset(0f, y), Offset(size.width, y),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(shortDateLabel(days.first().date), style = MaterialTheme.typography.labelSmall, color = c.muted, modifier = Modifier.weight(1f))
            Text("Today", style = MaterialTheme.typography.labelSmall, color = c.muted)
        }
    }
}

