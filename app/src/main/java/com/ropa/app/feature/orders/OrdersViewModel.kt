package com.ropa.app.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * My Orders (Figma 186:3415): loads every order with its line items and
 * forwards "track" navigation.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<OrderEntity>> = UiState.Loading,
        val itemsByOrder: Map<String, List<OrderItemEntity>> = emptyMap(),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenTracking(val orderId: String) : Event
    }

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 2)
    val events = _events.asSharedFlow()

    val state: StateFlow<State> = combine(
        orderRepository.observeOrders(),
        // Line items for every order, refreshed whenever any of them changes.
        orderRepository.observeOrders().flatMapLatest { orders ->
            if (orders.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(orders.map { o ->
                    orderRepository.observeItems(o.id).map { items -> o.id to items }
                }) { pairs -> pairs.toMap() }
            }
        },
    ) { orders, items ->
        State(
            ui = UiState.Success(orders),
            itemsByOrder = items,
        )
    }.stateIn(
        scope = viewModelScope,
        // Local Room data: keep collecting so new orders show up at once.
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = State(),
    )

    fun onTrack(orderId: String) {
        _events.tryEmit(Event.OpenTracking(orderId))
    }

    fun retry() {
        // Local-only Room data: the flows above re-emit automatically, so
        // there is nothing to reload manually here.
    }
}
