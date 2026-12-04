package com.ropa.app.feature.admin.products

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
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

/**
 * My products (13:4069) / pending product requests (14:4531). The same VM
 * serves both: only the approval flag differs. Writes go through
 * [CatalogRepository] so Room stays the single source of truth.
 */
@HiltViewModel
class AdminProductsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val pendingOnly: Boolean = savedStateHandle.get<Boolean>("pendingOnly") ?: false

    data class State(
        val ui: UiState<List<ProductEntity>> = UiState.Success(emptyList()),
        val pendingOnly: Boolean = false,
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenEditor(val productId: String) : Event
        data object Added : Event
        data class Message(val message: UiMessage) : Event
    }

    private val _state = MutableStateFlow(State(pendingOnly = pendingOnly))
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val session = authRepository.session.first()
            val brandId = session?.brandId.orEmpty()
            catalogRepository.observeProducts().collect { products ->
                val filtered = products.filter {
                    it.brandId == brandId && it.isApproved != pendingOnly
                }
                _state.update { it.copy(ui = UiState.Success(filtered)) }
            }
        }
    }

    fun onAction(product: ProductEntity) {
        if (pendingOnly) {
            viewModelScope.launch {
                catalogRepository.deleteProduct(product.id)
                _events.tryEmit(
                    Event.Message(UiMessage.res(com.ropa.app.R.string.admin_withdrawn)),
                )
            }
        } else {
            _events.tryEmit(Event.OpenEditor(product.id))
        }
    }

    fun onAddClick() {
        _events.tryEmit(Event.OpenEditor(""))
    }

    fun retry() {
        // Room-only read: the flow above re-emits automatically.
    }
}
