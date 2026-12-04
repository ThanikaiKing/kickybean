package com.phoenixdev.babykickcounter.ui.counting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import com.phoenixdev.babykickcounter.AppContainer
import com.phoenixdev.babykickcounter.R
import com.phoenixdev.babykickcounter.data.SessionRepository
import com.phoenixdev.babykickcounter.domain.Comparison
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Feel
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.domain.Usual
import com.phoenixdev.babykickcounter.ui.bean.Bean
import com.phoenixdev.babykickcounter.ui.bean.BeanPose
import com.phoenixdev.babykickcounter.ui.capitalised
import com.phoenixdev.babykickcounter.ui.clockText
import com.phoenixdev.babykickcounter.ui.components.AppBar
import com.phoenixdev.babykickcounter.ui.components.BodyText
import com.phoenixdev.babykickcounter.ui.components.CardStockButton
import com.phoenixdev.babykickcounter.ui.components.Pills
import com.phoenixdev.babykickcounter.ui.components.Push
import com.phoenixdev.babykickcounter.ui.components.ScreenColumn
import com.phoenixdev.babykickcounter.ui.components.ScreenHead
import com.phoenixdev.babykickcounter.ui.components.TextLink
import com.phoenixdev.babykickcounter.ui.kickViewModel
import com.phoenixdev.babykickcounter.ui.minutesSpoken
import com.phoenixdev.babykickcounter.ui.numberWord
import com.phoenixdev.babykickcounter.ui.roundedMinutes
import com.phoenixdev.babykickcounter.ui.safety.CallReason
import com.phoenixdev.babykickcounter.ui.safety.CallSheet
import com.phoenixdev.babykickcounter.ui.theme.TimerStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DoneUiState(
    val session: CountSession? = null,
    val usualMs: Long? = null,
    val unitPhone: String? = null,
    val feel: Feel? = null,
)

class DoneViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val id: Long = checkNotNull(handle["id"])
    private val _state = MutableStateFlow(DoneUiState())
    val state: StateFlow<DoneUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val session = c.sessions.byId(id)
            val finished = c.sessions.finished()
            _state.value = DoneUiState(
                session = session,
                usualMs = SessionRepository.usual(finished, excludeId = id),
                unitPhone = c.settings.current().unitPhone,
                feel = session?.feel,
            )
        }
    }

    fun setFeel(feel: Feel?) = _state.update { it.copy(feel = feel) }

    fun save(then: () -> Unit) {
        viewModelScope.launch {
            c.sessions.setFeel(id, _state.value.feel)
            then()
        }
    }

    fun discard(then: (Long) -> Unit) {
        viewModelScope.launch {
            c.sessions.setOutcome(id, Outcome.DISCARDED)
            then(id)
        }
    }
}

/** Ten reached: Bean cheers, and the time sits beside your usual. The count is already stored. */
@Composable
fun DoneScreen(onSaved: () -> Unit, onDiscarded: (Long) -> Unit) {
    val vm = kickViewModel { DoneViewModel(it, createSavedStateHandle()) }
    val state by vm.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf(false) }
    val duration = state.session?.durationMs

    // Leaving keeps the count: it's saved already, only the feel is optional.
    BackHandler { vm.save(onSaved) }

    Column(Modifier.fillMaxSize()) {
        AppBar(title = "Done") {
            if (duration != null) Text(clockText(duration), style = TimerStyle)
        }
        ScreenColumn(centered = true) {
            Push()
            Bean(BeanPose.Cheer, Modifier.width(170.dp))
            val s = state.session
            ScreenHead(
                if (s == null || duration == null) "Ten movements."
                else "${numberWord(s.count).capitalised()} movements in ${minutesSpoken(duration)}.",
                centered = true,
            )
            val usual = state.usualMs
            if (duration != null) {
                val usualText = usual?.let { minutesSpoken(roundedMinutes(it).coerceAtLeast(1) * 60_000) }
                val comparison = usual?.let { Usual.compare(duration, it) }
                BodyText(
                    when (comparison) {
                        null -> stringResource(R.string.done_no_usual)
                        Comparison.CLOSE -> stringResource(R.string.done_close, usualText!!)
                        Comparison.QUICKER -> stringResource(R.string.done_quicker, usualText!!)
                        Comparison.SLOWER -> stringResource(R.string.done_slower, usualText!!)
                    },
                    centered = true,
                )
                if (comparison == Comparison.SLOWER) {
                    TextLink(stringResource(R.string.feel_different), onClick = { sheet = true })
                }
            }
            Pills(
                legend = "How did they feel? (optional)",
                options = listOf(Feel.STRONG to "Strong", Feel.GENTLE to "Gentle", Feel.USUAL to "Like usual"),
                selected = state.feel,
                onSelect = vm::setFeel,
                centered = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Push()
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                CardStockButton("Save count", onClick = { vm.save(onSaved) }, enabled = state.session != null)
                TextLink("Discard", onClick = { vm.discard(onDiscarded) })
            }
        }
    }

    if (sheet) CallSheet(CallReason.FeelsDifferent, state.unitPhone, onDismiss = { sheet = false })
}
