package com.ropa.app.feature.superadmin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Finance & payouts (flows 44:651 / 47:1413 / 47:1464 / 47:1518). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SaFinanceViewModel @Inject constructor(
    catalogRepository: CatalogRepository,
    orderRepository: OrderRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<SaRow>> = UiState.Success(emptyList()),
        val gmv: Double = 0.0,
        val profit: Double = 0.0,
        val payouts: Double = 0.0,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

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
                catalogRepository.observeBrands(),
                catalogRepository.observeProducts(),
            ) { orders: List<OrderEntity>, items: List<OrderItemEntity>, brands: List<BrandEntity>, products: List<com.ropa.app.data.local.ProductEntity> ->
                val gmv = orders.sumOf { it.totalEgp }
                val profit = orders.filter { it.paymentMethod == "card" }
                    .sumOf { it.totalEgp * 0.1 }
                val payouts = orders.filter { it.paymentMethod != "card" }
                    .sumOf { it.totalEgp * 0.9 }
                val names = brands.associateBy { it.id }
                val productBrand = products.associateBy { it.id }
                val rows = brands.map { brand ->
                    val brandProductIds = productBrand.filterValues { it.brandId == brand.id }
                        .keys
                    val total = items.filter { it.productId in brandProductIds }
                        .sumOf { it.priceEgp * it.quantity }
                    SaRow(
                        id = brand.id,
                        title = brand.name,
                        subtitle = listOfNotNull(
                            names[brand.id]?.city,
                            com.ropa.app.core.util.EgpFormatter.amount(total),
                        ).joinToString(" · "),
                    )
                }
                State(
                    ui = UiState.Success(rows),
                    gmv = gmv,
                    profit = profit,
                    payouts = payouts,
                )
            }.collect { _state.emit(it) }
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
