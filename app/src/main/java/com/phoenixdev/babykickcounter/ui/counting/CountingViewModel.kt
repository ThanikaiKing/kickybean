package com.phoenixdev.babykickcounter.ui.counting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.data.prefs.Settings
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.reminders.Notifications
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

data class CountingUiState(
    val loading: Boolean = true,
    val session: CountSession = CountSession(),
    val now: Instant = Instant.EPOCH,
    val unitPhone: String? = null,
    /** Bumped on every accepted tap; drives Bean's alternating kick. */
    val kicks: Int = 0,
    val timedOut: Boolean = false,
    /** Set once a ten is stored; the screen then moves to "Ten reached". */
    val completedId: Long? = null,
    /** Set once the count is discarded; the screen then closes. */
    val closed: Boolean = false,
) {
    val elapsedMs: Long get() = session.activeMs(now)
}

private data class Flags(
    val loading: Boolean = true,
    val kicks: Int = 0,
    val timedOut: Boolean = false,
    val completedId: Long? = null,
    val closed: Boolean = false,
)

class CountingViewModel(private val c: AppContainer) : ViewModel() {

    private val session = MutableStateFlow(CountSession())
    private val flags = MutableStateFlow(Flags())
    private val writeLock = Mutex()

    private val settings: StateFlow<Settings> =
        c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    /** Ticks only while the screen is collecting, so nothing runs in the background. */
    private val ticker = flow {
        while (true) {
            emit(c.clock.instant())
            delay(250)
        }
    }

    val state: StateFlow<CountingUiState> =
        combine(session, flags, ticker, settings) { s, f, now, prefs ->
            CountingUiState(
                loading = f.loading,
                session = s,
                now = now,
                unitPhone = prefs.unitPhone,
                kicks = f.kicks,
                timedOut = f.timedOut,
                completedId = f.completedId,
                closed = f.closed,
            )
        }.onEach { ui ->
            // The foreground half of the two-hour check.
            if (!ui.loading && ui.session.isTimedOut(ui.now)) timeOut(ui.now)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000), CountingUiState())

    init {
        viewModelScope.launch {
            c.sessions.active()?.let { restored -> session.value = restored }
            Notifications.cancelTwoHours(c.appContext)
            flags.update { it.copy(loading = false) }
        }
    }

    fun tap() {
        if (flags.value.loading || flags.value.timedOut) return
        val now = c.clock.instant()
        val before = session.value
        if (before.isTimedOut(now)) {
            timeOut(now)
            return
        }
        val after = before.tap(now, guardOn = settings.value.doubleTapGuardOn)
        if (after === before) return // ignored: a double tap, or already at ten
        session.value = after
        flags.update { it.copy(kicks = it.kicks + 1) }
        if (settings.value.hapticsOn) {
            if (after.outcome == Outcome.COMPLETED) c.haptics.done() else c.haptics.tick()
        }
        persist { id ->
            if (after.outcome == Outcome.COMPLETED) flags.update { it.copy(completedId = id) }
        }
    }

    fun undo() {
        val after = session.value.undo()
        if (after === session.value) return
        session.value = after
        persist()
    }

    fun togglePause() {
        val now = c.clock.instant()
        val s = session.value
        if (!s.isStarted || !s.isOpen) return
        session.value = if (s.isPaused) s.resume(now) else s.pause(now)
        persist()
    }

    /** Ends the count without saving it. */
    fun discard() {
        val s = session.value
        if (s.isStarted) {
            session.value = s.discard(c.clock.instant())
            persist()
        }
        c.twoHourAlarm.cancel()
        flags.update { it.copy(closed = true) }
    }

    fun timeoutHandled() {
        c.pendingCallSheet.value = null
    }

    private fun timeOut(now: Instant) {
        val s = session.value
        if (!s.isOpen) return
        session.value = s.timeOut(now)
        flags.update { it.copy(timedOut = true) }
        c.pendingCallSheet.value = null
        persist()
        c.twoHourAlarm.cancel()
    }

    /** Writes the latest state in order; the first write assigns the session's id. */
    private fun persist(onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            writeLock.withLock {
                val current = session.value
                if (!current.isStarted) return@withLock
                val id = c.sessions.write(current)
                if (current.id == 0L) session.update { if (it.id == 0L) it.copy(id = id) else it }
                c.twoHourAlarm.sync(session.value)
                onSaved(id)
            }
        }
    }
}
