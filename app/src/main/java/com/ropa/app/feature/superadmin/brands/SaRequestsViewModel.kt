package com.ropa.app.feature.superadmin.brands

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.repository.CatalogRepository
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

/**
 * Requests (flow 33:5409): every pending brand and product, with approve /
 * cancel decisions (33:5536 / 33:5512).
 */
@HiltViewModel
class SaRequestsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    data class Item(
        val id: String,
        val kind: String, // brand | product
        val title: UiMessage,
        val subtitle: UiMessage,
    )

    data class State(
        val ui: UiState<List<Item>> = UiState.Success(emptyList()),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data class OpenBrand(val brandId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                catalogRepository.observeBrands(),
                catalogRepository.observeProducts(),
            ) { brands, products ->
                val items = mutableListOf<Item>()
                brands.filterNot { it.isApproved }.forEach { brand ->
                    items += Item(
                        id = brand.id,
                        kind = "brand",
                        title = UiMessage.res(
                            com.ropa.app.R.string.sa_notification_brand,
                            brand.name,
                        ),
                        subtitle = UiMessage.res(com.ropa.app.R.string.sa_brand_pending),
                    )
                }
                products.filterNot { it.isApproved }.forEach { product ->
                    items += Item(
                        id = product.id,
                        kind = "product",
                        title = UiMessage.res(
                            com.ropa.app.R.string.sa_notification_product,
                            product.name,
                        ),
                        subtitle = UiMessage.res(com.ropa.app.R.string.sa_brand_pending),
                    )
                }
                State(ui = UiState.Success(items))
            }.collect { _state.emit(it) }
        }
    }

    fun decide(item: Item, approve: Boolean) {
        viewModelScope.launch {
            if (item.kind == "brand") {
                val brand = catalogRepository.observeBrand(item.id).first()
                if (approve && brand != null) {
                    catalogRepository.saveBrand(brand.copy(isApproved = true, isSuspended = false))
                } else if (!approve) {
                    catalogRepository.deleteBrand(item.id)
                }
            } else {
                val product = catalogRepository.observeProduct(item.id).first()
                if (approve && product != null) {
                    catalogRepository.saveProduct(product.copy(isApproved = true))
                } else if (!approve) {
                    catalogRepository.deleteProduct(item.id)
                }
            }
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.admin_saved)))
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
