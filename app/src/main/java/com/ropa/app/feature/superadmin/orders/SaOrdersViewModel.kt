package com.ropa.app.feature.superadmin.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Global orders list with brand names and filters (flows 34:5621 / 34:5838). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SaOrdersViewModel @Inject constructor(
    catalogRepository: CatalogRepository,
    orderRepository: OrderRepository,
) : ViewModel() {

    data class Item(
        val order: OrderEntity,
        val brands: String,
        val statusLabel: String,
    )

    data class State(
        val ui: UiState<List<Item>> = UiState.Success(emptyList()),
        val filter: String = "all",
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenDetail(val orderId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 2)
    val events = _events.asSharedFlow()

    private val filterFlow = MutableStateFlow("all")
    private val ordersFlow = orderRepository.observeOrders()
    private val itemsFlow = ordersFlow.flatMapLatest { orders ->
        if (orders.isEmpty()) {
            flowOf(emptyList<OrderItemEntity>())
        } else {
            combine(orders.map { orderRepository.observeItems(it.id) }) { arrays ->
                arrays.flatMap { it.toList() }
            }
        }
    }

    init {
        viewModelScope.launch {
            combine(
                ordersFlow,
                itemsFlow,
                catalogRepository.observeProducts(),
                catalogRepository.observeBrands(),
                filterFlow,
            ) { orders: List<OrderEntity>,
                items: List<OrderItemEntity>,
                products: List<ProductEntity>,
                brands: List<BrandEntity>,
                filter: String ->
                val brandNames = brands.associateBy { it.id }
                val productBrands = products.associateBy { it.id }
                val rendered = orders.filter { matches(it.status, filter) }
                    .sortedByDescending { it.createdAt }
                    .map { order ->
                        val names = items.filter { it.orderId == order.id }
                            .mapNotNull { line ->
                                productBrands[line.productId]?.brandId?.let { brandNames[it]?.name }
                            }
                            .distinct()
                        Item(
                            order = order,
                            brands = names.joinToString(" · "),
                            statusLabel = order.status,
                        )
                    }
                State(ui = UiState.Success(rendered), filter = filter)
            }.collect { _state.emit(it) }
        }
    }

    fun onFilter(filter: String) {
        filterFlow.value = filter
        _state.update { it.copy(filter = filter) }
    }

    fun onBreakdown(orderId: String) {
        _events.tryEmit(Event.OpenDetail(orderId))
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }

    companion object {
        fun matches(status: String, filter: String): Boolean = when (filter) {
            "active" -> status in setOf("pending", "confirmed", "in_progress", "shipped")
            "canceled" -> status in setOf("canceled", "delivered")
            else -> true
        }
    }
}
