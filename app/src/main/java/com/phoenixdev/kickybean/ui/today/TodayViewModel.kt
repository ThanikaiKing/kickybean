package com.phoenixdev.kickybean.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phoenixdev.kickybean.AppContainer
import com.phoenixdev.kickybean.data.SessionRepository
import com.phoenixdev.kickybean.domain.CountSession
import com.phoenixdev.kickybean.domain.Gestation
import com.phoenixdev.kickybean.domain.Outcome
import com.phoenixdev.kickybean.data.prefs.Settings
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

    fun retry() = retry.value++

    fun undoDiscard(id: Long) {
        viewModelScope.launch { c.sessions.setOutcome(id, Outcome.COMPLETED) }
    }
}
