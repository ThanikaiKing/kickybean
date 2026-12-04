package com.phoenixdev.babykickcounter.ui.history

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.data.SessionRepository
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Outcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.ZoneId

/** One bar: the latest completed count's time to ten on that day, or null for no count. */
data class ChartDay(val date: LocalDate, val ms: Long?)

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState
    data object Error : HistoryUiState
    data class Content(
        val today: LocalDate,
        val days: List<ChartDay>,
        val usualMs: Long?,
        val sessions: List<CountSession>,
    ) : HistoryUiState
}

class HistoryViewModel(private val c: AppContainer) : ViewModel() {

    private val retry = MutableStateFlow(0)
    val zone: ZoneId get() = c.clock.zone

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<HistoryUiState> = retry.flatMapLatest {
        c.sessions.observeFinished()
            .map<List<CountSession>, HistoryUiState> { sessions ->
                if (sessions.isEmpty()) {
                    HistoryUiState.Empty
                } else {
                    val today = LocalDate.now(c.clock)
                    HistoryUiState.Content(
                        today = today,
                        days = chartDays(sessions, today, zone),
                        usualMs = SessionRepository.usual(sessions),
                        sessions = sessions,
                    )
                }
            }
            .onStart { emit(HistoryUiState.Loading) }
            .catch { e ->
                Log.e("History", "Couldn't read history", e)
                emit(HistoryUiState.Error)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    fun retry() = retry.value++

    companion object {
        const val DAYS = 14

        fun chartDays(sessions: List<CountSession>, today: LocalDate, zone: ZoneId): List<ChartDay> {
            val byDay = sessions.asSequence()
                .filter { it.outcome == Outcome.COMPLETED }
                .groupBy { it.startedAt!!.atZone(zone).toLocalDate() }
                .mapValues { (_, list) -> list.maxBy { it.startedAt!! }.durationMs }
            return (DAYS - 1 downTo 0).map { back ->
                val date = today.minusDays(back.toLong())
                ChartDay(date, byDay[date])
            }
        }
    }
}
