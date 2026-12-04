package com.ropa.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.FavoritesRepository
import com.ropa.app.data.repository.StyleProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Home feed (screen 08, node 185:1221) - feature 2 (style personalisation).
 * Merges the catalogue, favourites, cart badge and the style profile into
 * one render state; routes first-run users to onboarding exactly once.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val favoritesRepository: FavoritesRepository,
    private val cartRepository: CartRepository,
    private val styleProfileRepository: StyleProfileRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<ProductEntity>> = UiState.Loading,
        val bestsellers: List<ProductEntity> = emptyList(),
        val forYou: List<ProductEntity> = emptyList(),
        val brands: List<BrandEntity> = emptyList(),
        val favoriteIds: Set<String> = emptySet(),
        val cartCount: Int = 0,
        val onboarded: Boolean = true,
        val hasStyleProfile: Boolean = false,
    )

    sealed interface Event {
        data class OpenProduct(val productId: String) : Event
        data class OpenBrand(val brandId: String) : Event
        data object OpenCart : Event
        data class OpenSearch(val query: String, val category: String = "") : Event
        data object OpenSurvey : Event
        data object OpenOnboarding : Event
        data object RefreshError : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var onboardingShown = false

    init {
        viewModelScope.launch {
            // Room is the source of truth; refresh seeds it from the fake/remote catalogue.
            when (val result = catalogRepository.refresh()) {
                is AppResult.Error -> if (_state.value.ui is UiState.Loading) {
                    _events.tryEmit(Event.RefreshError)
                }
                else -> Unit
            }
        }

        viewModelScope.launch {
            combine(
                catalogRepository.observeProducts(),
                catalogRepository.observeBrands(),
                favoritesRepository.observeFavoriteProducts(),
                cartRepository.observeCount(),
                styleProfileRepository.profile,
            ) { products, brands, favorites, cartCount, profile ->
                val favoriteIds = favorites.map { it.id }.toSet()
                val styles = profile.styles
                State(
                    // An empty catalogue means the refresh failed before Room was seeded.
                    ui = UiState.Success(products),
                    bestsellers = products
                        .sortedWith(compareByDescending<ProductEntity> { it.rating }
                            .thenByDescending { it.reviewCount })
                        .take(BESTSELLER_COUNT),
                    forYou = personalise(products, styles),
                    brands = brands,
                    favoriteIds = favoriteIds,
                    cartCount = cartCount,
                    onboarded = profile.onboarded,
                    hasStyleProfile = styles.isNotEmpty(),
                )
            }.collect { next ->
                _state.update { next }
                if (!next.onboarded && !onboardingShown) {
                    onboardingShown = true
                    _events.tryEmit(Event.OpenOnboarding)
                }
            }
        }
    }

    /**
     * Feature 2: rank products whose style tags match the survey answers;
     * fall back to the whole catalogue (top rated) when nothing matches so
     * the feed never looks broken.
     */
    private fun personalise(products: List<ProductEntity>, styles: Set<String>): List<ProductEntity> {
        if (styles.isEmpty()) return emptyList()
        val matched = products.filter { p -> p.styleTags.any { it in styles } }
        val source = matched.ifEmpty { products }
        return source.sortedByDescending { it.rating * (1 + it.reviewCount) }
    }

    fun onProductClick(productId: String) {
        _events.tryEmit(Event.OpenProduct(productId))
    }

    fun onBrandClick(brandId: String) {
        _events.tryEmit(Event.OpenBrand(brandId))
    }

    fun onCartClick() {
        _events.tryEmit(Event.OpenCart)
    }

    fun onSearch(query: String, category: String = "") {
        _events.tryEmit(Event.OpenSearch(query.trim(), category))
    }

    fun onTakeSurvey() {
        _events.tryEmit(Event.OpenSurvey)
    }

    fun onSeeAll() {
        _events.tryEmit(Event.OpenSearch(""))
    }

    fun onFavoriteClick(product: ProductEntity) {
        viewModelScope.launch { favoritesRepository.toggle(product) }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        viewModelScope.launch {
            when (val result = catalogRepository.refresh()) {
                is AppResult.Error -> _state.update { it.copy(ui = UiState.Error(result.message)) }
                is AppResult.Failure -> _state.update { it.copy(ui = UiState.Error(result.message)) }
                else -> Unit
            }
        }
    }

    private companion object {
        const val BESTSELLER_COUNT = 6
    }
}
