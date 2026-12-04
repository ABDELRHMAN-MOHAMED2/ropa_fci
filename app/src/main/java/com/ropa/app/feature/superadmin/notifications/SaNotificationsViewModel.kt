package com.ropa.app.feature.superadmin.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.repository.CatalogRepository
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

/** Platform alerts (flow 30:4638): derived from pending approvals and orders. */
@HiltViewModel
class SaNotificationsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class Item(
        val key: String,
        val kind: String, // brand | product | order
        val targetId: String,
        val title: String,
        val subtitle: String,
    )

    data class State(
        val ui: UiState<List<Item>> = UiState.Success(emptyList()),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data object OpenRequests : Event
        data class OpenOrder(val orderId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 3)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                catalogRepository.observeBrands(),
                catalogRepository.observeProducts(),
                orderRepository.observeOrders(),
            ) { brands, products, orders ->
                val items = mutableListOf<Item>()
                brands.filterNot { it.isApproved }.forEach {
                    items += Item(
                        key = "brand:${it.id}",
                        kind = "brand",
                        targetId = it.id,
                        title = UiMessage.res(
                            com.ropa.app.R.string.sa_notification_brand,
                            it.name,
                        ).format(),
                        subtitle = UiMessage.res(com.ropa.app.R.string.sa_brand_pending).format(),
                    )
                }
                products.filterNot { it.isApproved }.forEach {
                    items += Item(
                        key = "product:${it.id}",
                        kind = "product",
                        targetId = it.id,
                        title = UiMessage.res(
                            com.ropa.app.R.string.sa_notification_product,
                            it.name,
                        ).format(),
                        subtitle = UiMessage.res(com.ropa.app.R.string.sa_brand_pending).format(),
                    )
                }
                orders.filter { it.status in setOf("pending", "confirmed") }.forEach {
                    items += Item(
                        key = "order:${it.id}",
                        kind = "order",
                        targetId = it.id,
                        title = UiMessage.res(
                            com.ropa.app.R.string.sa_notification_order,
                            it.id,
                        ).format(),
                        subtitle = UiMessage.res(com.ropa.app.R.string.status_pending).format(),
                    )
                }
                State(ui = UiState.Success(items))
            }.collect { _state.emit(it) }
        }
    }

    fun onItemClick(item: Item) {
        if (item.kind == "order") {
            _events.tryEmit(Event.OpenOrder(item.targetId))
        } else {
            _events.tryEmit(Event.OpenRequests)
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
