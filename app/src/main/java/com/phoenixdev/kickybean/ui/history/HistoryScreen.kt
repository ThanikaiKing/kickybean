package com.phoenixdev.kickybean.ui.history

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phoenixdev.kickybean.domain.CountSession
import com.phoenixdev.kickybean.domain.Outcome
import com.phoenixdev.kickybean.ui.bean.Bean
import com.phoenixdev.kickybean.ui.bean.BeanPose
import com.phoenixdev.kickybean.ui.components.AlertBox
import com.phoenixdev.kickybean.ui.components.AppBar
import com.phoenixdev.kickybean.ui.components.AppBarMeta
import com.phoenixdev.kickybean.ui.components.BodyText
import com.phoenixdev.kickybean.ui.components.CardStockButton
import com.phoenixdev.kickybean.ui.components.KickIcons
import com.phoenixdev.kickybean.ui.components.ListRow
import com.phoenixdev.kickybean.ui.components.Push
import com.phoenixdev.kickybean.ui.components.RowValue
import com.phoenixdev.kickybean.ui.components.ScreenColumn
import com.phoenixdev.kickybean.ui.components.ScreenHead
import com.phoenixdev.kickybean.ui.components.ScreenPadding
import com.phoenixdev.kickybean.ui.components.SkeletonBar
import com.phoenixdev.kickybean.ui.components.TextLink
import com.phoenixdev.kickybean.ui.dayLabel
import com.phoenixdev.kickybean.ui.kickViewModel
import com.phoenixdev.kickybean.ui.minutesShort
import com.phoenixdev.kickybean.ui.theme.Kick
import com.phoenixdev.kickybean.ui.theme.TornTopShape
import com.phoenixdev.kickybean.ui.theme.bleed
import com.phoenixdev.kickybean.ui.theme.paper
import com.phoenixdev.kickybean.ui.timeLabel
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun HistoryScreen(onStartCounting: () -> Unit, onOpenSession: (Long) -> Unit) {
    val vm = kickViewModel { HistoryViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val is24h = DateFormat.is24HourFormat(LocalContext.current)

    Column(Modifier.fillMaxSize()) {
        AppBar(title = "History") {
            if (state is HistoryUiState.Content) AppBarMeta("Last 14 days")
        }
        when (val s = state) {
            HistoryUiState.Loading -> Loading()
            HistoryUiState.Empty -> ScreenColumn(centered = true) {
                Push()
                Bean(BeanPose.Sleepy, Modifier.width(130.dp))
                ScreenHead("No counts yet.", centered = true)
                BodyText("Each count you finish lands here, with how long ten took.", centered = true)
                Push()
                CardStockButton("Start counting", onClick = onStartCounting)
            }
            HistoryUiState.Error -> ScreenColumn {
                AlertBox("Couldn’t open your history.", "Your counts are still on this phone. Try again.")
                TextLink("Retry", onClick = vm::retry)
            }
            is HistoryUiState.Content -> Content(s, vm.zone, is24h, onOpenSession)
        }
    }
}

@Composable
private fun Loading() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 16.dp)
            .semantics { contentDescription = "Loading your counts" },
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SkeletonBar(Modifier.fillMaxWidth(), height = 132.dp)
        SkeletonBar(Modifier.fillMaxWidth())
        SkeletonBar(Modifier.fillMaxWidth(0.55f))
        SkeletonBar(Modifier.fillMaxWidth())
        SkeletonBar(Modifier.fillMaxWidth(0.55f))
    }
}

@Composable
private fun Content(state: HistoryUiState.Content, zone: ZoneId, is24h: Boolean, onOpen: (Long) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 24.dp),
    ) {
        item(key = "chart") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .bleed(ScreenPadding)
                    .paper(Kick.colors.paper2, TornTopShape)
                    .padding(start = ScreenPadding, end = ScreenPadding, top = 28.dp, bottom = 20.dp),
            ) {
                MinutesChart(state.days, state.usualMs, Modifier.fillMaxWidth())
            }
        }
        itemsIndexed(state.sessions, key = { _, s -> s.id }) { index, session ->
            SessionRow(session, state.today, zone, is24h, showDivider = index > 0, onClick = { onOpen(session.id) })
        }
    }
}

@Composable
private fun SessionRow(
    s: CountSession,
    today: LocalDate,
    zone: ZoneId,
    is24h: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val start = s.startedAt!!.atZone(zone)
    ListRow(
        title = dayLabel(start.toLocalDate(), today),
        caption = timeLabel(start.toLocalTime(), is24h),
        onClick = onClick,
        showDivider = showDivider,
    ) {
        RowValue(if (s.outcome == Outcome.COMPLETED) minutesShort(s.durationMs ?: 0) else "${s.count} of ${s.target}")
        Icon(KickIcons.Chevron, contentDescription = null, tint = Kick.colors.muted)
    }
}
