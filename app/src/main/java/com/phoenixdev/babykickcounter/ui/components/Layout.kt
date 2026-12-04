package com.phoenixdev.babykickcounter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.phoenixdev.babykickcounter.ui.bean.Bean
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.theme.CardShape
import com.phoenixdev.babykickcounter.ui.theme.InputShape
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.theme.PillShape
import com.phoenixdev.babykickcounter.ui.theme.TornTopShape
import com.phoenixdev.babykickcounter.ui.theme.bleed
import com.phoenixdev.babykickcounter.ui.theme.paper

val ScreenPadding = 24.dp

/** The board's app bar: 64dp, an optional leading icon, a title, and trailing meta. */
@Composable
fun AppBar(
    title: String? = null,
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector? = null,
    navigationLabel: String? = null,
    onNavigate: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = if (navigationIcon != null) 8.dp else ScreenPadding, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (navigationIcon != null && onNavigate != null) {
            IconButton(onClick = onNavigate, modifier = Modifier.size(48.dp)) {
                Icon(navigationIcon, contentDescription = navigationLabel, tint = Kick.colors.ink)
            }
        }
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = Kick.colors.ink,
                modifier = Modifier.semantics { heading() },
            )
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun AppBarMeta(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = Kick.colors.muted)
}

/**
 * A scrolling screen body that is at least as tall as the viewport, so children can use
 * `weight` to push actions to the bottom, yet scrolls instead of clipping at large font sizes.
 */
@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    minHeight: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val floor = maxOf(maxHeight, minHeight ?: 0.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = floor)
                .padding(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, if (centered) Alignment.CenterVertically else Alignment.Top),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            content = content,
        )
    }
}

@Composable
fun ScreenHead(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        color = Kick.colors.ink,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun BodyText(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = Kick.colors.ink2,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

@Composable
fun SmallText(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = Kick.colors.muted,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

/** Bean standing on a torn green hill that runs to the screen edges. */
@Composable
fun BeanOnHill(pose: BeanPose = BeanPose.Idle, modifier: Modifier = Modifier, beanWidth: Dp = 190.dp) {
    Box(modifier.fillMaxWidth().bleed(ScreenPadding), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .paper(Kick.colors.hill, TornTopShape),
        )
        Bean(pose, Modifier.padding(top = 16.dp, bottom = 16.dp).width(beanWidth))
    }
}

/** A Paper2 well of label/value pairs, as on Today. */
@Composable
fun Well(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Kick.colors.paper2)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
fun WellRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Kick.colors.muted, modifier = Modifier.weight(1f))
        value()
    }
}

@Composable
fun WellValue(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        color = Kick.colors.ink,
        textAlign = TextAlign.End,
    )
}

/** A placeholder bar in Paper3 for loading states. */
@Composable
fun SkeletonBar(modifier: Modifier = Modifier, height: Dp = 18.dp) {
    Box(modifier.height(height).clip(if (height > 40.dp) InputShape else PillShape).background(Kick.colors.paper3))
}

/** A list row: key with optional caption on the left, trailing content on the right. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    onClick: (() -> Unit)? = null,
    role: Role? = Role.Button,
    showDivider: Boolean = true,
    trailing: @Composable () -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        if (showDivider) HorizontalDivider(thickness = 1.dp, color = Kick.colors.rule)
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(role = role, onClick = onClick) else Modifier)
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = Kick.colors.ink)
                if (caption != null) Text(caption, style = MaterialTheme.typography.bodySmall, color = Kick.colors.muted)
            }
            trailing()
        }
    }
}

@Composable
fun RowValue(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        color = Kick.colors.ink,
        maxLines = 1,
    )
}

@Composable
fun KickSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val c = Kick.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.card,
            checkedTrackColor = c.mint,
            checkedBorderColor = c.mint,
            uncheckedThumbColor = c.muted,
            uncheckedTrackColor = c.paper3,
            uncheckedBorderColor = c.muted,
        ),
    )
}

/** The board's error block: an alert icon, what broke, and what to do. */
@Composable
fun AlertBox(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(InputShape)
            .background(Kick.colors.paper2)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(KickIcons.Alert, contentDescription = null, tint = Kick.colors.error)
            Text(title, style = MaterialTheme.typography.titleSmall, color = Kick.colors.ink)
        }
        BodyText(body)
    }
}

/** Pushes what follows to the bottom of a [ScreenColumn]. */
@Composable
fun ColumnScope.Push() = Spacer(Modifier.weight(1f))
