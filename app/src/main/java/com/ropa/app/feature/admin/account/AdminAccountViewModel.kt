package com.ropa.app.feature.admin.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.repository.AiQuotaRepository
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.StyleProfile
import com.ropa.app.data.repository.StyleProfileRepository
import com.ropa.app.data.session.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Admin account (flow 18:5122). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AdminAccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val aiQuotaRepository: AiQuotaRepository,
    private val styleProfileRepository: StyleProfileRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    data class State(
        val session: UserSession? = null,
        val brandId: String = "",
        val brandName: String = "",
        val usedAttempts: Int = 0,
        val maxAttempts: Int = 3,
        val deleting: Boolean = false,
    )

    sealed interface Event {
        data class OpenBrand(val brandId: String) : Event
        data object OpenPolicies : Event
        data object OpenSizeGuide : Event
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
            if (catalogRepository.observeBrands().first().isEmpty()) {
                catalogRepository.refresh()
            }
        }
        viewModelScope.launch {
            combine(
                authRepository.session,
                catalogRepository.observeBrands(),
            ) { session, brands ->
                val resolvedId = session?.brandId?.takeIf { it.isNotBlank() }
                    ?: brands.firstOrNull()?.id.orEmpty()
                val resolvedName = brands.firstOrNull { it.id == resolvedId }?.name.orEmpty()
                Triple(session, resolvedId, resolvedName)
            }.collect { (session, resolvedId, resolvedName) ->
                _state.update {
                    it.copy(
                        session = session,
                        brandId = resolvedId,
                        brandName = resolvedName,
                    )
                }
            }
        }
        viewModelScope.launch {
            aiQuotaRepository.observeUsedThisMonth().collect { used ->
                _state.update { it.copy(usedAttempts = used) }
            }
        }
    }

    fun onBrandClick() {
        val brandId = _state.value.brandId.takeIf { it.isNotBlank() } ?: return
        _events.tryEmit(Event.OpenBrand(brandId))
    }

    fun onPoliciesClick() = _events.tryEmit(Event.OpenPolicies)

    fun onSizeGuideClick() = _events.tryEmit(Event.OpenSizeGuide)

    fun onResetStyleClick() {
        viewModelScope.launch {
            styleProfileRepository.save(StyleProfile())
            _events.tryEmit(
                Event.Message(UiMessage.res(com.ropa.app.R.string.admin_style_reset_done)),
            )
        }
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
            val result = authRepository.deleteAccount()
            _state.update { it.copy(deleting = false) }
            when (result) {
                is AppResult.Error -> _events.tryEmit(Event.Message(result.message))
                is AppResult.Failure -> _events.tryEmit(Event.Message(result.message))
                is AppResult.Success -> _events.tryEmit(Event.Deleted)
            }
        }
    }
}
