package com.ropa.app.feature.admin.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.FavoritesRepository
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

/** Discover (flows 13:3970 / 13:4031): products of the other brands. */
@HiltViewModel
class AdminDiscoverViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<ProductEntity>> = UiState.Success(emptyList()),
        val favoriteIds: Set<String> = emptySet(),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class OpenProduct(val productId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 2)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val session = authRepository.session.first()
            val brandId = session?.brandId.orEmpty()
            combine(
                catalogRepository.observeProducts(),
                favoritesRepository.observeFavoriteProducts(),
            ) { products, favorites ->
                State(
                    ui = UiState.Success(products.filter { it.brandId != brandId && it.isApproved }),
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

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
