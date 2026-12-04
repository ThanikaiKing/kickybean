package com.phoenixdev.babykickcounter.ui.counting

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phoenixdev.babykickcounter.KickApp
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.ui.animationsDisabled
import com.phoenixdev.babykickcounter.ui.bean.BEAN_ASPECT
import com.phoenixdev.babykickcounter.ui.bean.Bean
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.clockText
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.CardStockButton
import com.phoenixdev.babykickcounter.ui.components.EaseSnap
import com.phoenixdev.babykickcounter.ui.components.FootprintProgress
import com.phoenixdev.babykickcounter.ui.components.KickIcons
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.SmallText
import com.phoenixdev.babykickcounter.ui.components.StockStyle
import com.phoenixdev.babykickcounter.ui.components.TextLink
import com.phoenixdev.babykickcounter.ui.kickViewModel
import com.phoenixdev.babykickcounter.ui.minutesSpoken
import com.phoenixdev.babykickcounter.ui.safety.CallReason
import com.phoenixdev.babykickcounter.ui.safety.CallSheet
import com.phoenixdev.babykickcounter.ui.theme.CardShape
import com.phoenixdev.babykickcounter.ui.theme.CountStyle
import com.phoenixdev.babykickcounter.ui.theme.Kick
import com.phoenixdev.babykickcounter.ui.theme.TimerStyle
import com.phoenixdev.babykickcounter.ui.theme.paper
import kotlinx.coroutines.delay

@Composable
fun CountingScreen(onClose: () -> Unit, onCompleted: (Long) -> Unit) {
    val vm = kickViewModel { CountingViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val container = remember { KickApp.container(context) }
    val s = state.session
    var confirmEnd by rememberSaveable { mutableStateOf(false) }
    var pose by remember { mutableStateOf(BeanPose.Idle) }

    // Lets the two-hour receiver know this screen will open the call sheet itself.
    DisposableEffect(Unit) {
        container.countingScreenVisible = true
        onDispose { container.countingScreenVisible = false }
    }

    // The two-hour notification needs permission; ask once per launch if it's missing.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationAsk.asked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            NotificationAsk.asked = true
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.kicks) {
        if (state.kicks == 0 || animationsDisabled(context)) return@LaunchedEffect
        pose = if (state.kicks % 2 == 1) BeanPose.KickRight else BeanPose.KickLeft
        delay(300)
        pose = BeanPose.Idle
    }
    LaunchedEffect(state.completedId) {
        val id = state.completedId ?: return@LaunchedEffect
        delay(450) // let the tenth foot fill and Bean kick before moving on
        onCompleted(id)
    }
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val requestEnd = { if (s.isStarted && s.isOpen) confirmEnd = true else onClose() }
    BackHandler(enabled = !state.timedOut) { requestEnd() }

    Column(Modifier.fillMaxSize()) {
        AppBar(
            title = if (s.isPaused) "Paused" else "Counting",
            navigationIcon = KickIcons.Close,
            navigationLabel = "End count",
            onNavigate = requestEnd,
        ) {
            Text(
                clockText(state.elapsedMs),
                style = TimerStyle,
                color = if (s.isPaused) Kick.colors.muted else Kick.colors.ink,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "Time counting, " + minutesSpoken(state.elapsedMs)
                },
            )
        }
        val fontScale = LocalDensity.current.fontScale
        ScreenColumn(minHeight = (560 + 160 * (fontScale - 1f).coerceIn(0f, 1f)).dp) {
            Tally(s.count, s.target)
            TapPad(
                count = s.count,
                target = s.target,
                pose = pose,
                paused = s.isPaused,
                enabled = !state.loading && s.isOpen,
                onTap = vm::tap,
                modifier = Modifier.weight(1f).heightIn(min = 240.dp),
            )
            FootprintProgress(s.count, s.target, Modifier.fillMaxWidth())
            SmallText(stringResource(R.string.counting_hint), Modifier.fillMaxWidth(), centered = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CardStockButton(
                    text = "Undo last",
                    onClick = vm::undo,
                    style = StockStyle.Secondary,
                    icon = KickIcons.Undo,
                    enabled = s.count > 0 && s.isOpen,
                    modifier = Modifier.weight(1f),
                )
                CardStockButton(
                    text = if (s.isPaused) "Resume" else "Pause",
                    onClick = vm::togglePause,
                    style = StockStyle.Secondary,
                    icon = if (s.isPaused) KickIcons.Play else KickIcons.Pause,
                    enabled = s.isStarted && s.isOpen,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            containerColor = Kick.colors.card,
            title = { Text("End this count?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("It won’t be saved. You can start again any time.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextLink("End count", onClick = { confirmEnd = false; vm.discard() }, color = Kick.colors.ink)
            },
            dismissButton = { TextLink("Keep counting", onClick = { confirmEnd = false }) },
        )
    }

    if (state.timedOut) {
        CallSheet(
            reason = CallReason.TimedOut(s.count),
            unitPhone = state.unitPhone,
            onDismiss = {
                vm.timeoutHandled()
                onClose()
            },
        )
    }
}

private object NotificationAsk {
    var asked = false
}

@Composable
private fun Tally(count: Int, target: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = "$count of $target"
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        BasicText(
            text = count.toString(),
            style = CountStyle.copy(color = Kick.colors.ink),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 88.sp),
            modifier = Modifier.heightIn(max = 112.dp).alignByBaseline(),
        )
        Text(
            "of $target",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
            color = Kick.colors.muted,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** Bean is the button: a card-stock pad with a 6dp lip that presses down. */
@Composable
private fun TapPad(
    count: Int,
    target: Int,
    pose: BeanPose,
    paused: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Kick.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lip by animateDpAsState(if (pressed && enabled) 1.dp else 6.dp, tween(120, easing = EaseSnap), label = "padLip")

    Box(modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (6.dp - lip).roundToPx()) }
                .drawBehind {
                    drawRoundRect(c.edge, topLeft = Offset(0f, lip.toPx()), size = size, cornerRadius = CornerRadius(24.dp.toPx()))
                }
                .clip(CardShape)
                .paper(c.paper2, CardShape)
                .border(1.dp, if (pressed) c.edge else c.rule, CardShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onTap,
                )
                .semantics { contentDescription = "Count a movement, $count of $target" }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val beanWidth = minOf(168.dp, (maxHeight - 56.dp).coerceAtLeast(64.dp) * BEAN_ASPECT)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Bean(pose, Modifier.width(beanWidth))
                    Text(
                        if (paused) "Paused. Tap Bean to carry on." else "Tap Bean when baby moves",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.ink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                }
            }
        }
    }
}
