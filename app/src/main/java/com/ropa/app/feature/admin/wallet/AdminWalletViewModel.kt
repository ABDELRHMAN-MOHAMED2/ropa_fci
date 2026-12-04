package com.ropa.app.feature.admin.wallet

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

/** Wallet / payouts (flows 13:4438 / 16:4995 / 16:5046 / 18:5087). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AdminWalletViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<OrderEntity>> = UiState.Success(emptyList()),
        val totalPurchases: Double = 0.0,
        val netProfit: Double = 0.0,
    )

    sealed interface Event {
        data class OpenOrder(val orderId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 2)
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

            combine(ordersFlow, itemsFlow) { orders, items ->
                val relevant = orders.filter { order ->
                    items[order.id].orEmpty().any { it.productId in ownedIds }
                }
                val purchases = relevant.sumOf { it.totalEgp }
                // Demo settlement rule: Ropa keeps 10% of card orders only.
                val profit = relevant.sumOf { order ->
                    if (order.paymentMethod == "card") order.totalEgp * 0.9 else order.totalEgp
                }
                State(
                    ui = UiState.Success(relevant.sortedByDescending { it.createdAt }),
                    totalPurchases = purchases,
                    netProfit = profit,
                )
            }.collect { _state.emit(it) }
        }
    }

    fun onOrderClick(orderId: String) {
        _events.tryEmit(Event.OpenOrder(orderId))
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
