package com.phoenixdev.babykickcounter.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.theme.StockShape
import com.phoenixdev.babykickcounter.ui.theme.paper

val EaseSnap = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

enum class StockStyle { Primary, Secondary, Loud }

private val LipRest = 5.dp
private val LipPressed = 1.dp

/**
 * A card-stock button: 56dp tall with a solid lip below in a darker shade.
 * Pressing moves the face down 4dp and the lip shrinks to 1dp, like pressing card.
 */
@Composable
fun CardStockButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: StockStyle = StockStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val c = Kick.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading
    val lip by animateDpAsState(
        targetValue = if (pressed && active) LipPressed else LipRest,
        animationSpec = tween(120, easing = EaseSnap),
        label = "lip",
    )
    val (face, lipColor, border) = when (style) {
        StockStyle.Primary -> Triple(c.pear, c.pearDeep, Color.Transparent)
        StockStyle.Secondary -> Triple(c.card, c.edge, c.rule)
        StockStyle.Loud -> Triple(c.coral, c.error, Color.Transparent)
    }

    Box(
        modifier
            .fillMaxWidth()
            .padding(bottom = LipRest)
            .alpha(if (enabled) 1f else 0.55f)
            .semantics { if (loading) stateDescription = "Working" },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, (LipRest - lip).roundToPx()) }
                .drawBehind {
                    val r = 16.dp.toPx()
                    drawRoundRect(lipColor, topLeft = Offset(0f, lip.toPx()), size = size, cornerRadius = CornerRadius(r))
                }
                .clip(StockShape)
                .paper(face, StockShape)
                .border(1.dp, border, StockShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = active,
                    role = Role.Button,
                    onClick = onClick,
                )
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(24.dp), color = c.ink, strokeWidth = 2.5.dp)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) Icon(icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(24.dp))
                    Text(text, style = MaterialTheme.typography.labelLarge, color = c.ink, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** A quiet text link in Blue: underlined while pressed, at least 48dp tall. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Kick.colors.link,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(StockShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (pressed) Kick.colors.ink else color,
            textDecoration = if (pressed) TextDecoration.Underline else null,
            textAlign = TextAlign.Center,
        )
    }
}
