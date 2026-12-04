package com.ropa.app.feature.checkout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Order confirmation (Figma 186:2696): loads the freshly placed order so
 * the summary card shows the real snapshot, never placeholder data.
 */
@HiltViewModel
class OrderConfirmedViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val orderId: String = savedStateHandle.get<String>("orderId").orEmpty()

    data class State(
        val ui: UiState<OrderEntity> = UiState.Loading,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            orderRepository.observeOrder(orderId).collect { order ->
                _state.update {
                    it.copy(
                        ui = if (order == null) {
                            UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server))
                        } else {
                            UiState.Success(order)
                        },
                    )
                }
            }
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        viewModelScope.launch {
            val order = orderRepository.observeOrder(orderId)
                .first()
                ?: return@launch _state.update {
                    it.copy(ui = UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server)))
                }
            _state.update { it.copy(ui = UiState.Success(order)) }
        }
    }
}
