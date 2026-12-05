package com.ropa.app.feature.listing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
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

/**
 * Search / listing (screen 09, node 185:1402 + filters sheet 185:1496).
 * Owns query, category chip, sort order and the advanced filter set;
 * the fragment only renders and forwards clicks.
 */
@HiltViewModel
class ListingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val favoritesRepository: FavoritesRepository,
) : ViewModel() {

    /** Advanced filters picked in [FiltersBottomSheet] (185:1496). */
    data class Filters(
        val price: String = "",      // under_500 | 500_1000 | over_1000 | ""
        val size: String = "",
        val modest: Boolean = false,
    ) {
        val activeCount: Int
            get() = (if (price.isNotEmpty()) 1 else 0) +
                (if (size.isNotEmpty()) 1 else 0) +
                (if (modest) 1 else 0)
    }

    enum class Sort { NEWEST, PRICE_LOW, PRICE_HIGH, RATING }

    data class State(
        val ui: UiState<List<ProductEntity>> = UiState.Loading,
        val query: String = "",
        val category: String = "",
        val sort: Sort = Sort.NEWEST,
        val filters: Filters = Filters(),
        val favoriteIds: Set<String> = emptySet(),
    ) {
        val resultCount: Int get() = (ui as? UiState.Success)?.data?.size ?: 0
    }

    sealed interface Event {
        data class OpenProduct(val productId: String) : Event
        data object OpenFilters : Event
    }

    private val _state = MutableStateFlow(
        State(
            query = savedStateHandle.get<String>("query").orEmpty(),
            category = savedStateHandle.get<String>("category").orEmpty(),
        ),
    )
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private var lastProducts: List<ProductEntity> = emptyList()

    init {
        viewModelScope.launch {
            if (catalogRepository.observeProducts().first().isEmpty()) {
                catalogRepository.refresh()
            }
        }
        viewModelScope.launch {
            combine(
                catalogRepository.observeProducts(),
                favoritesRepository.observeFavoriteProducts(),
            ) { products, favorites -> products to favorites.map { it.id }.toSet() }
                .collect { (products, favoriteIds) ->
                    lastProducts = products
                    _state.update { it.copy(favoriteIds = favoriteIds) }
                    apply()
                }
        }
    }

    /** Re-filters the latest catalogue snapshot with the current criteria. */
    private fun apply() {
        val s = _state.value
        val filtered = lastProducts.asSequence()
            .filter { p -> matchesQuery(p, s.query) }
            .filter { p -> matchesCategory(p, s.category) }
            .filter { p -> matchesFilters(p, s.filters) }
            .toList()
        val sorted = when (s.sort) {
            Sort.NEWEST -> filtered.sortedByDescending { it.updatedAt }
            Sort.PRICE_LOW -> filtered.sortedBy { it.priceEgp }
            Sort.PRICE_HIGH -> filtered.sortedByDescending { it.priceEgp }
            Sort.RATING -> filtered.sortedByDescending { it.rating * (1 + it.reviewCount) }
        }
        _state.update { it.copy(ui = UiState.Success(sorted)) }
    }

    private fun matchesQuery(p: ProductEntity, query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim()
        return p.name.contains(q, true) ||
            p.nameEn?.contains(q, true) == true ||
            p.brandName.contains(q, true)
    }

    private fun matchesCategory(p: ProductEntity, category: String): Boolean = when (category) {
        "" -> true
        CATEGORY_CLOTHING -> p.category in CLOTHING_CATEGORIES
        CATEGORY_CARE -> p.category == "other" || p.category == "accessories"
        else -> p.category.equals(category, true)
    }

    private fun matchesFilters(p: ProductEntity, f: Filters): Boolean {
        val priceOk = when (f.price) {
            "under_500" -> p.priceEgp < 500
            "500_1000" -> p.priceEgp >= 500 && p.priceEgp <= 1000
            "over_1000" -> p.priceEgp > 1000
            else -> true
        }
        val sizeOk = f.size.isEmpty() || f.size in p.sizes
        // "Modest only" = full-coverage categories (185:1496 switch).
        val modestOk = !f.modest || p.category in MODEST_CATEGORIES
        return priceOk && sizeOk && modestOk
    }

    fun onQueryChanged(query: String) {
        _state.update { it.copy(query = query) }
        refresh()
    }

    fun onCategorySelected(category: String) {
        _state.update { it.copy(category = category) }
        refresh()
    }

    fun onSortSelected(sort: Sort) {
        _state.update { it.copy(sort = sort) }
        refresh()
    }

    fun onFiltersApplied(filters: Filters) {
        _state.update { it.copy(filters = filters) }
        refresh()
    }

    fun onClearFilters() {
        _state.update { it.copy(filters = Filters()) }
        refresh()
    }

    fun onOpenFilters() {
        _events.tryEmit(Event.OpenFilters)
    }

    fun onProductClick(productId: String) {
        _events.tryEmit(Event.OpenProduct(productId))
    }

    fun onFavoriteClick(product: ProductEntity) {
        viewModelScope.launch { favoritesRepository.toggle(product) }
    }

    private fun refresh() {
        apply()
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        refresh()
    }

    private companion object {
        const val CATEGORY_CLOTHING = "clothing"
        const val CATEGORY_CARE = "care"
        val CLOTHING_CATEGORIES =
            setOf("tops", "bottoms", "dresses", "outerwear", "shoes", "bags", "accessories")
        val MODEST_CATEGORIES = setOf("dresses", "outerwear", "bottoms")
    }
}
