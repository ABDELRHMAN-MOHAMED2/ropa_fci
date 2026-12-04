package com.ropa.app.feature.admin.orders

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

/** Order review (flows 16:4777 / 16:4812): advance the fulfilment status. */
@HiltViewModel
class AdminOrderReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val orderId: String = savedStateHandle.get<String>("orderId").orEmpty()

    data class State(
        val ui: UiState<OrderEntity> = UiState.Loading,
        val items: List<OrderItemEntity> = emptyList(),
        val nextStatus: String? = null,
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
            ) { order, lines ->
                if (order == null) {
                    State(ui = UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server)))
                } else {
                    State(
                        ui = UiState.Success(order),
                        items = lines,
                        nextStatus = OrderRepository.STATUS_FLOW
                            .indexOf(order.status)
                            .takeIf { it >= 0 }
                            ?.let { OrderRepository.STATUS_FLOW.getOrNull(it + 1) },
                    )
                }
            }.collect { _state.emit(it) }
        }
    }

    fun advanceStatus() {
        val next = _state.value.nextStatus ?: return
        viewModelScope.launch {
            orderRepository.updateStatus(orderId, next)
            _events.tryEmit(
                Event.Message(UiMessage.res(com.ropa.app.R.string.admin_order_status_updated)),
            )
        }
    }

    fun onTrackClick() {
        _events.tryEmit(Event.OpenTracking(orderId))
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
