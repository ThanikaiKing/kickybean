package com.phoenixdev.babykickcounter.ui.today

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.data.prefs.ReminderSlot
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Gestation
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.components.AlertBox
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.AppBarMeta
import com.phoenixdev.babykickcounter.ui.components.BeanOnHill
import com.phoenixdev.babykickcounter.ui.components.CardStockButton
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.ScreenHead
import com.phoenixdev.babykickcounter.ui.components.SkeletonBar
import com.phoenixdev.babykickcounter.ui.components.SmallText
import com.phoenixdev.babykickcounter.ui.components.TextLink
import com.phoenixdev.babykickcounter.ui.components.Well
import com.phoenixdev.babykickcounter.ui.components.WellRow
import com.phoenixdev.babykickcounter.ui.components.WellValue
import com.phoenixdev.babykickcounter.ui.capitalised
import com.phoenixdev.babykickcounter.ui.dayLabel
import com.phoenixdev.babykickcounter.ui.gestationLabel
import com.phoenixdev.babykickcounter.ui.kickViewModel
import com.phoenixdev.babykickcounter.ui.minutesShort
import com.phoenixdev.babykickcounter.ui.roundedMinutes
import com.phoenixdev.babykickcounter.ui.safety.CallReason
import com.phoenixdev.babykickcounter.ui.safety.CallSheet
import com.phoenixdev.babykickcounter.ui.timeLabel
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TodayScreen(
    snackbar: SnackbarHostState,
    discardedId: Long?,
    onDiscardHandled: () -> Unit,
    onStartCounting: () -> Unit,
) {
    val vm = kickViewModel { TodayViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val is24h = DateFormat.is24HourFormat(LocalContext.current)
    var sheet by remember { mutableStateOf<CallReason?>(null) }

    LaunchedEffect(discardedId) {
        val id = discardedId ?: return@LaunchedEffect
        onDiscardHandled()
        val result = snackbar.showSnackbar("Count discarded.", actionLabel = "Undo", duration = SnackbarDuration.Long)
        if (result == SnackbarResult.ActionPerformed) vm.undoDiscard(id)
    }

    Column {
        AppBar(title = "Today") {
            state.gestation?.let { AppBarMeta(gestationLabel(it)) }
        }
        ScreenColumn {
            BeanOnHill(BeanPose.Idle)
            Column {
                ScreenHead(if (state.active != null) "Your count is still going." else "Ready when baby is.")
                val g = state.gestation
                if (g != null && g.weeks < Gestation.COUNTING_FROM_WEEK) {
                    SmallText(stringResource(R.string.counting_from_week), Modifier.fillMaxWidth())
                }
            }
            CardStockButton(
                text = if (state.active != null) "Continue counting" else "Start counting",
                onClick = onStartCounting,
                enabled = !state.loading,
            )
            when {
                state.error -> {
                    AlertBox("Couldn’t open your history.", "Your counts are still on this phone. Try again.")
                    TextLink("Retry", onClick = vm::retry)
                }
                else -> TodayWell(state, is24h, vm.zone)
            }
            TextLink(
                stringResource(R.string.feel_different),
                onClick = { sheet = CallReason.FeelsDifferent },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }

    sheet?.let { reason ->
        CallSheet(reason, state.settings.unitPhone, onDismiss = { sheet = null })
    }
}

@Composable
private fun TodayWell(state: TodayUiState, is24h: Boolean, zone: ZoneId) {
    Well {
        WellRow("Last count") {
            if (state.loading) SkeletonBar(Modifier.width(120.dp))
            else WellValue(state.last?.let { lastCountText(it, state.today, zone) } ?: "Your first count shows here")
        }
        WellRow("Your usual") {
            if (state.loading) SkeletonBar(Modifier.width(90.dp))
            else WellValue(state.usualMs?.let { "About ${roundedMinutes(it).coerceAtLeast(1)} min" } ?: "After 3 counts")
        }
        WellRow("Reminder") {
            if (state.loading) {
                SkeletonBar(Modifier.width(100.dp))
            } else {
                val s = state.settings
                WellValue(
                    if (s.reminderEnabled) {
                        ReminderSlot.of(s.reminderTime).name.lowercase().capitalised() + ", " + timeLabel(s.reminderTime, is24h)
                    } else {
                        "Off"
                    },
                )
            }
        }
    }
}

fun lastCountText(s: CountSession, today: LocalDate, zone: ZoneId): String {
    val day = dayLabel(s.startedAt!!.atZone(zone).toLocalDate(), today)
    return when (s.outcome) {
        Outcome.COMPLETED -> "$day, ${minutesShort(s.durationMs ?: 0)}"
        else -> "$day, ${s.count} in 2 h"
    }
}
