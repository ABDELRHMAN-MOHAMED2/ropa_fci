package com.ropa.app.feature.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.FavoritesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Favorites tab (Figma 186:3119 / empty 186:3198): observes Room favorites,
 * toggles hearts and adds a saved product straight to the cart.
 */
@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val cartRepository: CartRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<ProductEntity>> = UiState.Loading,
        val favoriteIds: Set<String> = emptySet(),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenProduct(val productId: String) : Event
        data object OpenSearch : Event
        data object AddedToCart : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            favoritesRepository.observeFavoriteProducts().collect { products ->
                _state.update {
                    it.copy(
                        ui = UiState.Success(products),
                        favoriteIds = products.map { p -> p.id }.toSet(),
                    )
                }
            }
        }
    }

    fun onProductClick(productId: String) {
        _events.tryEmit(Event.OpenProduct(productId))
    }

    fun onFavoriteClick(product: ProductEntity) {
        viewModelScope.launch { favoritesRepository.toggle(product) }
    }

    fun addToCart(product: ProductEntity) {
        viewModelScope.launch {
            cartRepository.add(product, null, null)
            _events.tryEmit(Event.AddedToCart)
        }
    }

    fun onExploreClick() {
        _events.tryEmit(Event.OpenSearch)
    }

    fun retry() {
        // Room-only read: the flow above re-emits automatically.
    }
}
