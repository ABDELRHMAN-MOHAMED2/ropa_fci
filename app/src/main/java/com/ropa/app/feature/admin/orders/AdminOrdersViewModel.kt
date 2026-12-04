package com.ropa.app.feature.admin.orders

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Admin orders (flows 13:4108 / 15:4726). Only orders containing one of
 * the brand's products are visible; the status chips filter the same list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AdminOrdersViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val initialFilter: String = savedStateHandle.get<String>("statusFilter").orEmpty()

    data class State(
        val ui: UiState<List<OrderEntity>> = UiState.Success(emptyList()),
        val filter: String = "",
        val itemsByOrder: Map<String, List<OrderItemEntity>> = emptyMap(),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenReview(val orderId: String) : Event
    }

    private val _state = MutableStateFlow(State(filter = initialFilter))
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 3)
    val events = _events.asSharedFlow()

    private val ordersFlow = orderRepository.observeOrders()
    private val itemsFlow = ordersFlow.flatMapLatest { orders ->
        if (orders.isEmpty()) {
            flowOf(emptyMap<String, List<OrderItemEntity>>())
        } else {
            combine(orders.map { order ->
                orderRepository.observeItems(order.id).map { order.id to it }
            }) { pairs -> pairs.toMap() }
        }
    }

    init {
        viewModelScope.launch {
            val session = authRepository.session.first()
            val brandId = session?.brandId.orEmpty()
            val ownedIds = catalogRepository.observeProducts().first()
                .filter { it.brandId == brandId }.map { it.id }.toSet()

            combine(ordersFlow, itemsFlow, _state.map { it.filter }) { orders, items, filter ->
                val relevant = orders.filter { order ->
                    items[order.id].orEmpty().any { it.productId in ownedIds } &&
                        (filter.isBlank() || matchesFilter(order.status, filter))
                }
                State(
                    ui = UiState.Success(relevant),
                    filter = filter,
                    itemsByOrder = items,
                )
            }.collect { _state.emit(it) }
        }
    }

    fun onFilter(filter: String) {
        _state.update { it.copy(filter = filter) }
    }

    fun onReview(orderId: String) {
        _events.tryEmit(Event.OpenReview(orderId))
    }

    fun retry() {
        // Room-only read: the flow above re-emits automatically.
    }

    companion object {
        /** Filter ids match the toggle-group button ids' semantic values. */
        fun matchesFilter(status: String, filter: String): Boolean = when (filter) {
            "pending" -> status == "pending" || status == "confirmed"
            "progress" -> status == "in_progress"
            "shipped" -> status == "shipped" || status == "delivered"
            else -> true
        }
    }
}
