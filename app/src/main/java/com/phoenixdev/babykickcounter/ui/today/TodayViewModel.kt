package com.phoenixdev.babykickcounter.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.data.SessionRepository
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Gestation
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.data.prefs.Settings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

data class TodayUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val settings: Settings = Settings(),
    val gestation: Gestation? = null,
    val active: CountSession? = null,
    val last: CountSession? = null,
    val usualMs: Long? = null,
)

class TodayViewModel(private val c: AppContainer) : ViewModel() {

    private val retry = MutableStateFlow(0)

    private val today = flow {
        while (true) {
            emit(LocalDate.now(c.clock))
            delay(60_000)
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<TodayUiState> = retry.flatMapLatest {
        combine(c.settings.settings, c.sessions.observeFinished(), c.sessions.observeActive(), today) { settings, finished, active, day ->
            TodayUiState(
                loading = false,
                today = day,
                settings = settings,
                gestation = settings.dueDate?.let { Gestation.from(it, day) },
                active = active?.takeIf { it.isStarted },
                last = finished.firstOrNull(),
                usualMs = SessionRepository.usual(finished),
            )
        }.catch { emit(TodayUiState(loading = false, error = true)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    val zone: ZoneId get() = c.clock.zone

    init {
        // A count left running past two hours while the app was closed: close it, and if
        // that happened within the last hour, open the call sheet.
        viewModelScope.launch {
            val now = c.clock.instant()
            val changed = c.sessions.timeOutStale(now)
            if (changed.isNotEmpty()) c.twoHourAlarm.cancel()
            changed.filter { Duration.between(it.endedAt, now) < Duration.ofHours(1) }
                .maxByOrNull { it.startedAt!! }
                ?.let { c.pendingCallSheet.value = it.count }
        }
    }

    fun retry() = retry.value++

    fun undoDiscard(id: Long) {
        viewModelScope.launch { c.sessions.setOutcome(id, Outcome.COMPLETED) }
    }
}
