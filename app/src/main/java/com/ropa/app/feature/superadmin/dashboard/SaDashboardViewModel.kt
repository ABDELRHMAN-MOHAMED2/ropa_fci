package com.ropa.app.feature.superadmin.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.AiUsageEntity
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.repository.AiQuotaRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Platform overview (flow 37:6809): GMV, profit, brands and AI attempts. */
@HiltViewModel
class SaDashboardViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
    aiQuotaRepository: AiQuotaRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<Unit> = UiState.Success(Unit),
        val gmv: Double = 0.0,
        val profit: Double = 0.0,
        val activeBrands: Int = 0,
        val pendingBrands: Int = 0,
        val aiAttempts: Int = 0,
    )

    sealed interface Event {
        data object OpenBrands : Event
        data object OpenRequests : Event
        data object OpenOrders : Event
        data object OpenFinance : Event
        data object OpenCatalog : Event
        data object OpenAi : Event
        data object OpenSettings : Event
        data object OpenAlerts : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            if (catalogRepository.observeBrands().first().isEmpty()) {
                catalogRepository.refresh()
            }
        }
        viewModelScope.launch {
            combine(
                catalogRepository.observeBrands(),
                orderRepository.observeOrders(),
                aiQuotaRepository.observePlatformAttempts(),
            ) { brands: List<BrandEntity>, orders: List<OrderEntity>, usage: List<AiUsageEntity> ->
                val gmv = orders.sumOf { it.totalEgp }
                State(
                    ui = UiState.Success(Unit),
                    gmv = gmv,
                    // Demo platform revenue: 10% commission on card orders.
                    profit = orders.filter { it.paymentMethod == "card" }
                        .sumOf { it.totalEgp * 0.1 },
                    activeBrands = brands.count { it.isApproved && !it.isSuspended },
                    pendingBrands = brands.count { !it.isApproved },
                    aiAttempts = usage.sumOf { it.attempts },
                )
            }.collect { _state.emit(it) }
        }
    }

    fun onBrandsClick() = _events.tryEmit(Event.OpenBrands)
    fun onRequestsClick() = _events.tryEmit(Event.OpenRequests)
    fun onOrdersClick() = _events.tryEmit(Event.OpenOrders)
    fun onFinanceClick() = _events.tryEmit(Event.OpenFinance)
    fun onCatalogClick() = _events.tryEmit(Event.OpenCatalog)
    fun onAiClick() = _events.tryEmit(Event.OpenAi)
    fun onSettingsClick() = _events.tryEmit(Event.OpenSettings)
    fun onAlertsClick() = _events.tryEmit(Event.OpenAlerts)

    fun retry() {
        _state.update { it.copy(ui = com.ropa.app.core.util.UiState.Loading) }
        viewModelScope.launch { catalogRepository.refresh() }
    }
}
