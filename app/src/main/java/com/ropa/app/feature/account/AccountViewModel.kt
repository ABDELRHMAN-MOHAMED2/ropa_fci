package com.ropa.app.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.repository.AiQuotaRepository
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.session.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

/**
 * Account tab (Figma 186:3313): session details, quota readout and the
 * sign-out / delete-account actions. All backend calls stay in the repo.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val aiQuotaRepository: AiQuotaRepository,
) : ViewModel() {

    data class State(
        val session: UserSession? = null,
        val usedAttempts: Int = 0,
        val maxAttempts: Int = 3,
        val deleting: Boolean = false,
    )

    sealed interface Event {
        data object OpenOrders : Event
        data object OpenStyleSurvey : Event
        data object OpenPolicies : Event
        data object SignedOut : Event
        data object Deleted : Event
        data class Message(val message: UiMessage) : Event
    }

    private val _state = MutableStateFlow(State(maxAttempts = aiQuotaRepository.maxAttemptsPerMonth))
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 6)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            authRepository.session.collect { session ->
                _state.update { it.copy(session = session) }
            }
        }
        viewModelScope.launch {
            aiQuotaRepository.observeUsedThisMonth().collect { used ->
                _state.update { it.copy(usedAttempts = used) }
            }
        }
    }

    fun onOrdersClick() {
        _events.tryEmit(Event.OpenOrders)
    }

    fun onStyleClick() {
        _events.tryEmit(Event.OpenStyleSurvey)
    }

    fun onPoliciesClick() {
        _events.tryEmit(Event.OpenPolicies)
    }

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

    fun memberSinceLabel(): String = YearMonth.now().toString()
}
