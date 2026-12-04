package com.ropa.app.feature.superadmin.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.session.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Super Admin account (flow 47:1911): session, policies, settings. */
@HiltViewModel
class SaAccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    data class State(
        val session: UserSession? = null,
        val deleting: Boolean = false,
    )

    sealed interface Event {
        data object OpenPolicies : Event
        data object OpenSettings : Event
        data object SignedOut : Event
        data object Deleted : Event
        data class Message(val message: UiMessage) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 5)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            authRepository.session.collect { session ->
                _state.update { it.copy(session = session) }
            }
        }
    }

    fun onPoliciesClick() = _events.tryEmit(Event.OpenPolicies)

    fun onSettingsClick() = _events.tryEmit(Event.OpenSettings)

    fun onSignOutClick() {
        viewModelScope.launch {
            authRepository.signOut()
            _events.tryEmit(Event.SignedOut)
        }
    }

    fun onDeleteConfirmed() {
        if (_state.value.deleting) return
        _state.update { it.copy(deleting = true) }
        viewModelScope.launch {
            when (val result = authRepository.deleteAccount()) {
                is AppResult.Error -> {
                    _state.update { it.copy(deleting = false) }
                    _events.tryEmit(Event.Message(result.message))
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(deleting = false) }
                    _events.tryEmit(Event.Message(result.message))
                }
                is AppResult.Success -> {
                    _state.update { it.copy(deleting = false) }
                    _events.tryEmit(Event.Deleted)
                }
            }
        }
    }
}
