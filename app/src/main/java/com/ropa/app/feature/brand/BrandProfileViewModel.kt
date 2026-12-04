package com.ropa.app.feature.brand

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Brand profile derived from the flows board, reusing User design tokens. */
@HiltViewModel
class BrandProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

    private val brandId: String = savedStateHandle.get<String>("brandId").orEmpty()

    data class State(
        val ui: UiState<BrandEntity> = UiState.Loading,
        val products: List<ProductEntity> = emptyList(),
        val favoriteIds: Set<String> = emptySet(),
    )

    sealed interface Event {
        data class OpenProduct(val productId: String) : Event
        data object OpenPolicies : Event
        data class OpenLink(val url: String) : Event
        data class Message(val message: UiMessage) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                catalogRepository.observeBrand(brandId),
                catalogRepository.observeProducts(),
                favoritesRepository.observeFavoriteProducts(),
            ) { brand, products, favorites ->
                State(
                    ui = if (brand == null) {
                        UiState.Error(UiMessage.res(com.ropa.app.R.string.brand_not_found))
                    } else {
                        UiState.Success(brand)
                    },
                    products = products.filter { it.brandId == brandId },
                    favoriteIds = favorites.map { it.id }.toSet(),
                )
            }.collect { _state.emit(it) }
        }
    }

    fun onProductClick(productId: String) {
        _events.tryEmit(Event.OpenProduct(productId))
    }

    fun onFavoriteClick(product: ProductEntity) {
        viewModelScope.launch { favoritesRepository.toggle(product) }
    }

    fun onPoliciesClick() {
        _events.tryEmit(Event.OpenPolicies)
    }

    fun onWhatsappClick() = openContact { it.whatsapp }

    fun onCallClick() = openContact { it.phone }

    fun onInstagramClick() = openContact { it.instagram }

    fun onWebsiteClick() = openContact { it.website }

    private fun openContact(selector: (BrandEntity) -> String?) {
        val brand = (_state.value.ui as? UiState.Success)?.data ?: return
        val value = selector(brand)?.takeIf { it.isNotBlank() }
        if (value == null) {
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.feature_soon)))
        } else {
            _events.tryEmit(Event.OpenLink(value))
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        viewModelScope.launch { catalogRepository.refresh() }
    }
}
