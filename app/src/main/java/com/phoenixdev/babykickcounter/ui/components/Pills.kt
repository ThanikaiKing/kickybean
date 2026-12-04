package com.phoenixdev.babykickcounter.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.theme.PillShape

/**
 * A single-choice row of pills. Tapping the chosen pill again clears it when [allowNone].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Pills(
    legend: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T?) -> Unit,
    modifier: Modifier = Modifier,
    allowNone: Boolean = true,
    centered: Boolean = false,
) {
    val c = Kick.colors
    Column(modifier, horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
        Text(
            legend,
            style = MaterialTheme.typography.labelMedium,
            color = c.ink2,
            modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
        )
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (value, label) ->
                val isOn = value == selected
                val bg by animateColorAsState(if (isOn) c.ink else c.card, tween(220), label = "pill")
                Box(
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(PillShape)
                        .background(bg)
                        .border(1.dp, if (isOn) Color.Transparent else c.edge, PillShape)
                        .selectable(
                            selected = isOn,
                            role = Role.RadioButton,
                            onClick = { onSelect(if (isOn && allowNone) null else value) },
                        )
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = if (isOn) c.paper else c.ink)
                }
            }
        }
    }
}

/** Ten footprints that fill in Mint as movements are counted. Colour is never the only signal. */
@Composable
fun FootprintProgress(count: Int, target: Int, modifier: Modifier = Modifier) {
    val c = Kick.colors
    Row(
        modifier.clearAndSetSemantics { contentDescription = "$count of $target movements counted" },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        repeat(target) { i ->
            val tint by animateColorAsState(if (i < count) c.mint else c.edge, tween(220), label = "foot")
            Icon(KickIcons.Foot, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}
