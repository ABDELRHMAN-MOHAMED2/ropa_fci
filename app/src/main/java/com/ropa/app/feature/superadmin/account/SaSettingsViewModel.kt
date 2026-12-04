package com.ropa.app.feature.superadmin.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.repository.PlatformAdminRepository
import com.ropa.app.feature.superadmin.dashboard.SaRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** System settings (flows 45:839 / 47:2276 / 47:2308). */
@HiltViewModel
class SaSettingsViewModel @Inject constructor(
    private val platformAdminRepository: PlatformAdminRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<SaRow>> = UiState.Success(emptyList()),
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 3)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            platformAdminRepository.observeInvites().collect { invites ->
                _state.update {
                    it.copy(
                        ui = UiState.Success(invites.map { invite ->
                            SaRow(
                                id = invite.email,
                                title = invite.email,
                                subtitle = invite.role,
                            )
                        }),
                    )
                }
            }
        }
    }

    fun invite(email: String, role: String) {
        if (email.isBlank()) return
        viewModelScope.launch {
            platformAdminRepository.invite(email.trim(), role)
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.sa_invited)))
        }
    }

    fun revoke(email: String) {
        viewModelScope.launch { platformAdminRepository.revoke(email) }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
