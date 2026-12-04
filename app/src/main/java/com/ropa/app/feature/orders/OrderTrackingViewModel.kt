package com.ropa.app.feature.orders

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
 * Order tracking (Figma 186:3451): maps the order status onto the
 * 5-step timeline (placed → confirmed → shipped → out for delivery →
 * delivered) and derives the ETA. Pure logic, no Android imports.
 */
@HiltViewModel
class OrderTrackingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val orderId: String = savedStateHandle.get<String>("orderId").orEmpty()

    data class State(
        val ui: UiState<OrderEntity> = UiState.Loading,
        /** Index of the last completed step (0..4). */
        val currentStep: Int = 0,
        val canceled: Boolean = false,
        val etaMillis: Long = 0L,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            orderRepository.observeOrder(orderId).collect { order ->
                if (order == null) {
                    _state.update { it.copy(ui = UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server))) }
                    return@collect
                }
                _state.update {
                    it.copy(
                        ui = UiState.Success(order),
                        currentStep = stepFor(order.status),
                        canceled = order.status == "canceled",
                        // Demo courier SLA: 3 days after the order was placed.
                        etaMillis = order.createdAt + 3L * 24 * 60 * 60 * 1000,
                    )
                }
            }
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        viewModelScope.launch {
            val order = orderRepository.observeOrder(orderId).first()
            if (order == null) {
                _state.update { it.copy(ui = UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server))) }
            } else {
                _state.update {
                    it.copy(
                        ui = UiState.Success(order),
                        currentStep = stepFor(order.status),
                        canceled = order.status == "canceled",
                        etaMillis = order.createdAt + 3L * 24 * 60 * 60 * 1000,
                    )
                }
            }
        }
    }

    companion object {
        /** Status → last completed timeline step (0..4). */
        fun stepFor(status: String): Int = when (status) {
            "pending" -> 0
            "confirmed" -> 1
            "in_progress" -> 2
            "shipped" -> 3
            "delivered" -> 4
            else -> 0
        }
    }
}
