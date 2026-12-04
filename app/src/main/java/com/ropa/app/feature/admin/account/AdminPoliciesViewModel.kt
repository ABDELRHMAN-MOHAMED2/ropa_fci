package com.ropa.app.feature.admin.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Seller policy editor (flow 18:5638). */
@HiltViewModel
class AdminPoliciesViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    data class State(
        val shipping: String = "",
        val returns: String = "",
        val privacy: String = "",
        val saving: Boolean = false,
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data object Saved : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var brand: BrandEntity? = null

    init {
        viewModelScope.launch {
            val session = authRepository.session.first()
            brand = catalogRepository.observeBrand(session?.brandId.orEmpty()).first()
            _state.update {
                it.copy(
                    shipping = brand?.policyShipping.orEmpty(),
                    returns = brand?.policyReturns.orEmpty(),
                    privacy = brand?.policyPrivacy.orEmpty(),
                )
            }
        }
    }

    fun onShipping(value: String) = _state.update { it.copy(shipping = value) }
    fun onReturns(value: String) = _state.update { it.copy(returns = value) }
    fun onPrivacy(value: String) = _state.update { it.copy(privacy = value) }

    fun save() {
        if (_state.value.saving) return
        val current = brand ?: return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val s = _state.value
            catalogRepository.saveBrand(
                current.copy(
                    policyShipping = s.shipping.takeIf { it.isNotBlank() },
                    policyReturns = s.returns.takeIf { it.isNotBlank() },
                    policyPrivacy = s.privacy.takeIf { it.isNotBlank() },
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            brand = current.copy(
                policyShipping = s.shipping.takeIf { it.isNotBlank() },
                policyReturns = s.returns.takeIf { it.isNotBlank() },
                policyPrivacy = s.privacy.takeIf { it.isNotBlank() },
            )
            _state.update { it.copy(saving = false) }
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.admin_policies_saved)))
            _events.tryEmit(Event.Saved)
        }
    }
}
