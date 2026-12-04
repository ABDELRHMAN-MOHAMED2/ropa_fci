package com.ropa.app.feature.admin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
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
 * Brand-owner dashboard (flows 13:3920 / 13:4046). Every KPI is derived
 * from Room: the owned brand, its products and the orders containing them.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AdminDashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<BrandEntity> = UiState.Loading,
        val salesEgp: Double = 0.0,
        val pendingOrders: Int = 0,
        val productCount: Int = 0,
        val rating: Double = 0.0,
        val brandId: String = "",
        val userName: String = "",
    )

    sealed interface Event {
        data object OpenProducts : Event
        data object OpenOrders : Event
        data object OpenAnalysis : Event
        data object OpenRequests : Event
        data object OpenSizeGuide : Event
        data object OpenReturns : Event
        data object OpenNotifications : Event
        data class OpenBrand(val brandId: String) : Event
    }

    private val _brandId = MutableStateFlow("")
    private val _userName = MutableStateFlow("")
    private val brandFlow = _brandId.flatMapLatest { catalogRepository.observeBrand(it) }
    private val allProductsFlow = catalogRepository.observeProducts()
    private val productsFlow = _brandId.flatMapLatest { id ->
        allProductsFlow.map { products -> products.filter { it.brandId == id } }
    }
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

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 6)
    val events = _events.asSharedFlow()

    init {
        loadBrand(forceRefresh = false)

        viewModelScope.launch {
            combine(
                brandFlow,
                productsFlow,
                ordersFlow,
                itemsFlow,
                _userName,
            ) { brand, products, orders, items, userName ->
                val ownedIds = products.map { it.id }.toSet()
                val relevant = orders.filter { order ->
                    items[order.id].orEmpty().any { it.productId in ownedIds }
                }
                State(
                    ui = if (brand == null) {
                        UiState.Error(UiMessage.res(com.ropa.app.R.string.brand_not_found))
                    } else {
                        UiState.Success(brand)
                    },
                    salesEgp = relevant.sumOf { it.totalEgp },
                    pendingOrders = relevant.count { it.status in PENDING_STATUSES },
                    productCount = products.size,
                    rating = brand?.rating ?: 0.0,
                    brandId = _brandId.value,
                    userName = userName,
                )
            }.collect { _state.emit(it) }
        }
    }

    fun onProductsClick() = _events.tryEmit(Event.OpenProducts)

    fun onOrdersClick() = _events.tryEmit(Event.OpenOrders)

    fun onAnalysisClick() = _events.tryEmit(Event.OpenAnalysis)

    fun onRequestsClick() = _events.tryEmit(Event.OpenRequests)

    fun onSizeGuideClick() = _events.tryEmit(Event.OpenSizeGuide)

    fun onReturnsClick() = _events.tryEmit(Event.OpenReturns)

    fun onNotificationsClick() = _events.tryEmit(Event.OpenNotifications)

    fun onBrandClick() {
        val brand = (_state.value.ui as? UiState.Success)?.data ?: return
        _events.tryEmit(Event.OpenBrand(brand.id))
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        loadBrand(forceRefresh = true)
    }

    private fun loadBrand(forceRefresh: Boolean) {
        viewModelScope.launch {
            if (forceRefresh || catalogRepository.observeBrands().first().isEmpty()) {
                catalogRepository.refresh()
            }
            val session = authRepository.session.first()
            val brandId = session?.brandId?.takeIf { it.isNotBlank() }
                ?: catalogRepository.observeBrands().first().firstOrNull()?.id.orEmpty()
            _brandId.value = brandId
            _userName.value = session?.name.orEmpty()
        }
    }

    private companion object {
        val PENDING_STATUSES = setOf("pending", "confirmed", "in_progress")
    }
}
