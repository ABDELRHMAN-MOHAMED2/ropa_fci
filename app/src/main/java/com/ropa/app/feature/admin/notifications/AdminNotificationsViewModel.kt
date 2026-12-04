package com.ropa.app.feature.admin.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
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
 * Notifications (flow 13:4239). The app bar badge is fed by the same list:
 * new orders to review and product requests awaiting Super Admin approval.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AdminNotificationsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class Item(
        val id: String,
        val title: com.ropa.app.core.util.UiMessage,
        val body: com.ropa.app.core.util.UiMessage,
        val kind: String, // order | request
    )

    data class State(
        val ui: UiState<List<Item>> = UiState.Success(emptyList()),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenOrder(val orderId: String) : Event
        data object OpenRequests : Event
    }

    private val _state = MutableStateFlow(State())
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
            val products = catalogRepository.observeProducts().first()
                .filter { it.brandId == brandId }
            val ownedIds = products.filter { it.isApproved }.map { it.id }.toSet()

            combine(
                ordersFlow,
                itemsFlow,
                catalogRepository.observeProducts(),
            ) { orders, items, allProducts ->
                val itemsForBrand = mutableListOf<Item>()

                orders.filter { order ->
                    order.status in setOf("pending", "confirmed") &&
                        items[order.id].orEmpty().any { it.productId in ownedIds }
                }.forEach { order ->
                    itemsForBrand += Item(
                        id = order.id,
                        title = com.ropa.app.core.util.UiMessage.res(
                            com.ropa.app.R.string.admin_notification_order,
                            order.id,
                        ),
                        body = com.ropa.app.core.util.UiMessage.res(
                            com.ropa.app.R.string.admin_order_review,
                        ),
                        kind = "order",
                    )
                }

                allProducts.filter { it.brandId == brandId && !it.isApproved }.forEach { product ->
                    itemsForBrand += Item(
                        id = product.id,
                        title = com.ropa.app.core.util.UiMessage.res(
                            com.ropa.app.R.string.admin_notification_request,
                            product.name,
                        ),
                        body = com.ropa.app.core.util.UiMessage.res(
                            com.ropa.app.R.string.admin_pending_approval,
                        ),
                        kind = "request",
                    )
                }

                State(ui = UiState.Success(itemsForBrand))
            }.collect { _state.emit(it) }
        }
    }

    fun onItemClick(item: Item) {
        if (item.kind == "order") {
            _events.tryEmit(Event.OpenOrder(item.id))
        } else {
            _events.tryEmit(Event.OpenRequests)
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
