package com.ropa.app.feature.superadmin.orders

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Order overrides (flow 34:5688): status, carrier and refund decisions. */
@HiltViewModel
class SaOrderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val orderId: String = savedStateHandle.get<String>("orderId").orEmpty()

    data class State(
        val ui: UiState<OrderEntity> = UiState.Loading,
        val items: List<OrderItemEntity> = emptyList(),
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data class OpenTracking(val orderId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                orderRepository.observeOrder(orderId),
                orderRepository.observeItems(orderId),
            ) { order, items ->
                State(
                    ui = if (order == null) {
                        UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server))
                    } else UiState.Success(order),
                    items = items,
                )
            }.collect { _state.emit(it) }
        }
    }

    fun updateCarrier(carrier: String) {
        if (carrier.isBlank()) return
        viewModelScope.launch {
            orderRepository.updateCarrier(orderId, carrier.trim())
            notifySaved()
        }
    }

    fun cancelOrder() = changeStatus("canceled")

    fun approveRefund() = changeStatus("canceled")

    private fun changeStatus(status: String) {
        viewModelScope.launch {
            orderRepository.updateStatus(orderId, status)
            notifySaved()
        }
    }

    private suspend fun notifySaved() {
        _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.sa_order_updated)))
    }

    fun onTrackClick() {
        _events.tryEmit(Event.OpenTracking(orderId))
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
