package com.ropa.app.feature.superadmin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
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

/** Product moderation & catalog governance (flows 44:648 / 47:1595). */
@HiltViewModel
class SaCatalogViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<SaRow>> = UiState.Success(emptyList()),
        val categories: List<String> = emptyList(),
        val approved: Int = 0,
        val pending: Int = 0,
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data class OpenProduct(val productId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            catalogRepository.observeProducts().collect { products ->
                val pending = products.filterNot { it.isApproved }
                _state.update {
                    it.copy(
                        ui = UiState.Success(pending.map { product ->
                            SaRow(
                                id = product.id,
                                title = product.name,
                                subtitle = product.brandName,
                                actionLabel = null,
                            )
                        }),
                        categories = products.filter { it.isApproved }
                            .map { it.category }.filter { it.isNotBlank() }.distinct().sorted(),
                        approved = products.count { it.isApproved },
                        pending = pending.size,
                    )
                }
            }
        }
    }

    fun onRowClick(row: SaRow) {
        _events.tryEmit(Event.OpenProduct(row.id))
    }

    fun approveProduct(id: String) {
        viewModelScope.launch {
            val product = catalogRepository.observeProduct(id).first() ?: return@launch
            catalogRepository.saveProduct(product.copy(isApproved = true))
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.admin_saved)))
        }
    }

    fun rejectProduct(id: String) {
        viewModelScope.launch { catalogRepository.deleteProduct(id) }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
