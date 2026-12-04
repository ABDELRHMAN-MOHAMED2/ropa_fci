package com.ropa.app.feature.admin.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Best sellers and per-product piece counts (flows 16:4855 / 16:4893). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AdminAnalysisViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class ProductStat(
        val productId: String,
        val name: String,
        val pieces: Int,
        val revenueEgp: Double,
    )

    data class State(
        val ui: UiState<List<ProductStat>> = UiState.Success(emptyList()),
        val totalPieces: Int = 0,
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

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
            val session = authRepository.session.first()
            val brandId = session?.brandId.orEmpty()
            val products = catalogRepository.observeProducts().first()
                .filter { it.brandId == brandId }
            val names = products.associateBy { it.id }

            itemsFlow.map { items ->
                val stats = items
                    .filter { it.productId in names }
                    .groupBy { it.productId }
                    .map { (id, lines) ->
                        ProductStat(
                            productId = id,
                            name = names[id]?.name.orEmpty(),
                            pieces = lines.sumOf { it.quantity },
                            revenueEgp = lines.sumOf { it.priceEgp * it.quantity },
                        )
                    }
                    .sortedByDescending { it.pieces }
                State(
                    ui = UiState.Success(stats),
                    totalPieces = stats.sumOf { it.pieces },
                )
            }.collect { _state.emit(it) }
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
