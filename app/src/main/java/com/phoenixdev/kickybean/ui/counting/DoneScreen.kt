package com.phoenixdev.kickybean.ui.counting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.phoenixdev.kickybean.ui.bean.Bean
import com.phoenixdev.kickybean.ui.bean.BeanPose
import com.phoenixdev.kickybean.ui.capitalised
import com.phoenixdev.kickybean.ui.clockText
import com.phoenixdev.kickybean.ui.components.AppBar
import com.phoenixdev.kickybean.ui.components.CardStockButton
import com.phoenixdev.kickybean.ui.components.Pills
import com.phoenixdev.kickybean.ui.components.Push
import com.phoenixdev.kickybean.ui.components.ScreenColumn
import com.phoenixdev.kickybean.ui.components.ScreenHead
import com.phoenixdev.kickybean.ui.components.TextLink
import com.phoenixdev.kickybean.ui.kickViewModel
import com.phoenixdev.kickybean.ui.minutesSpoken
import com.phoenixdev.kickybean.ui.numberWord
import com.phoenixdev.kickybean.ui.theme.TimerStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DoneUiState(
    val session: CountSession? = null,
    val feel: Feel? = null,
)

class DoneViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val id: Long = checkNotNull(handle["id"])
    private val _state = MutableStateFlow(DoneUiState())
    val state: StateFlow<DoneUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val session = c.sessions.byId(id)
            _state.value = DoneUiState(
                session = session,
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

/** Ten reached: Bean cheers and shows the time. The count is already stored. */
@Composable
fun DoneScreen(onSaved: () -> Unit, onDiscarded: (Long) -> Unit) {
    val vm = kickViewModel { DoneViewModel(it, createSavedStateHandle()) }
    val state by vm.state.collectAsStateWithLifecycle()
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
}
