package com.phoenixdev.kickybean.ui.history

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import com.phoenixdev.kickybean.AppContainer
import com.phoenixdev.kickybean.domain.CountSession
import com.phoenixdev.kickybean.domain.Feel
import com.phoenixdev.kickybean.domain.Outcome
import com.phoenixdev.kickybean.ui.capitalised
import com.phoenixdev.kickybean.ui.clockText
import com.phoenixdev.kickybean.ui.components.AppBar
import com.phoenixdev.kickybean.ui.components.KickIcons
import com.phoenixdev.kickybean.ui.components.ListRow
import com.phoenixdev.kickybean.ui.components.RowValue
import com.phoenixdev.kickybean.ui.components.ScreenColumn
import com.phoenixdev.kickybean.ui.components.ScreenHead
import com.phoenixdev.kickybean.ui.components.SkeletonBar
import com.phoenixdev.kickybean.ui.components.SmallText
import com.phoenixdev.kickybean.ui.components.Well
import com.phoenixdev.kickybean.ui.components.WellRow
import com.phoenixdev.kickybean.ui.components.WellValue
import com.phoenixdev.kickybean.ui.countWord
import com.phoenixdev.kickybean.ui.dayLabel
import com.phoenixdev.kickybean.ui.kickViewModel
import com.phoenixdev.kickybean.ui.minutesSpoken
import com.phoenixdev.kickybean.ui.theme.Kick
import com.phoenixdev.kickybean.ui.timeLabel
import com.phoenixdev.kickybean.ui.timeWithSeconds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

class SessionDetailViewModel(c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val id: Long = checkNotNull(handle["id"])
    val zone: ZoneId = c.clock.zone
    val today: LocalDate = LocalDate.now(c.clock)
    val session: StateFlow<CountSession?> =
        c.sessions.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun SessionDetailScreen(onBack: () -> Unit) {
    val vm = kickViewModel { SessionDetailViewModel(it, createSavedStateHandle()) }
    val session by vm.session.collectAsStateWithLifecycle()
    val is24h = DateFormat.is24HourFormat(LocalContext.current)
    val s = session
    val start = s?.startedAt?.atZone(vm.zone)

    Column(Modifier.fillMaxSize()) {
        AppBar(
            title = start?.let { dayLabel(it.toLocalDate(), vm.today) } ?: "Count",
            navigationIcon = KickIcons.Back,
            navigationLabel = "Back",
            onNavigate = onBack,
        )
        ScreenColumn {
            if (s == null || start == null) {
                SkeletonBar(height = 28.dp)
                return@ScreenColumn
            }
            ScreenHead(
                if (s.outcome == Outcome.COMPLETED) "Ten movements in ${minutesSpoken(s.durationMs ?: 0)}."
                else "${countWord(s.count).capitalised()} of ${s.target}.",
            )
            Well {
                WellRow("Started") { WellValue(timeLabel(start.toLocalTime(), is24h)) }
                if (s.pausedMs >= 60_000) WellRow("Paused for") { WellValue(minutesSpoken(s.pausedMs)) }
                WellRow("Felt") {
                    WellValue(
                        when (s.feel) {
                            Feel.STRONG -> "Strong"
                            Feel.GENTLE -> "Gentle"
                            Feel.USUAL -> "Like usual"
                            null -> "Not noted"
                        },
                    )
                }
            }
            Column {
                Text(
                    "Each movement",
                    style = MaterialTheme.typography.titleSmall,
                    color = Kick.colors.ink,
                    modifier = Modifier.semantics { heading() },
                )
                SmallText("Time after the first tap includes any pauses.")
                s.movements.forEachIndexed { i, at ->
                    ListRow(
                        title = "${i + 1}. ${timeWithSeconds(at, vm.zone, is24h)}",
                        onClick = null,
                        role = null,
                        showDivider = i > 0,
                    ) {
                        RowValue("+" + clockText(Duration.between(s.startedAt, at).toMillis()))
                    }
                }
            }
        }
    }
}

