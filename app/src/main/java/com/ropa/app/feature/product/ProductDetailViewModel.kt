package com.ropa.app.feature.product

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.CompareRepository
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

/**
 * Product detail (Figma 195:210): gallery, sizes, compare + AI entry,
 * reviews, favourite toggle and add-to-cart. All decisions live here.
 */
@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val favoritesRepository: FavoritesRepository,
    private val compareRepository: CompareRepository,
    private val cartRepository: CartRepository,
) : ViewModel() {

    private val productId: String = savedStateHandle.get<String>("productId").orEmpty()

    data class State(
        val ui: UiState<ProductEntity> = UiState.Loading,
        val reviews: List<ReviewEntity> = emptyList(),
        val isFavorite: Boolean = false,
        val inCompare: Boolean = false,
        val selectedSize: String? = null,
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data object AddedToCart : Event
        data class OpenAi(val productId: String) : Event
        data class OpenBrand(val brandId: String) : Event
        data object OpenCompare : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 6)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            combine(
                catalogRepository.observeProduct(productId),
                catalogRepository.observeReviews(productId),
                favoritesRepository.observeIsFavorite(productId),
                compareRepository.observeIsSelected(productId),
            ) { product, reviews, favorite, inCompare ->
                State(
                    ui = if (product == null) {
                        UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server))
                    } else {
                        UiState.Success(product)
                    },
                    reviews = reviews.sortedByDescending { it.createdAt },
                    isFavorite = favorite,
                    inCompare = inCompare,
                    selectedSize = _state.value.selectedSize,
                )
            }.collect { next ->
                // Keep the chosen size only while the product still offers it.
                val product = (next.ui as? UiState.Success)?.data
                val size = next.selectedSize?.takeIf { it in (product?.sizes ?: emptyList()) }
                _state.update { next.copy(selectedSize = size) }
            }
        }
    }

    fun selectSize(size: String) {
        _state.update { it.copy(selectedSize = size) }
    }

    fun toggleFavorite() {
        val product = (_state.value.ui as? UiState.Success)?.data ?: return
        viewModelScope.launch { favoritesRepository.toggle(product) }
    }

    fun toggleCompare() {
        val product = (_state.value.ui as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            if (_state.value.inCompare) {
                compareRepository.remove(product.id)
                return@launch
            }
            when (val result = compareRepository.add(product)) {
                is AppResult.Error -> _events.tryEmit(Event.Message(result.message))
                is AppResult.Failure -> _events.tryEmit(Event.Message(result.message))
                is AppResult.Success ->
                    _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.compare_added)))
            }
        }
    }

    fun addToCart() {
        val product = (_state.value.ui as? UiState.Success)?.data ?: return
        if (product.sizes.isNotEmpty() && _state.value.selectedSize == null) {
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.product_select_size)))
            return
        }
        viewModelScope.launch {
            cartRepository.add(product, _state.value.selectedSize, null)
            _events.tryEmit(Event.AddedToCart)
        }
    }

    fun openAi() {
        _events.tryEmit(Event.OpenAi(productId))
    }

    fun openBrand() {
        val product = (_state.value.ui as? UiState.Success)?.data ?: return
        _events.tryEmit(Event.OpenBrand(product.brandId))
    }

    fun openCompare() {
        _events.tryEmit(Event.OpenCompare)
    }

    fun onShareClick() {
        _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.feature_soon)))
    }

    fun onSizeGuideClick() {
        _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.product_size_guide)))
    }

    fun onWriteReviewClick() {
        _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.feature_soon)))
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
        viewModelScope.launch {
            val result = catalogRepository.refresh()
            if (result is AppResult.Error) {
                _state.update { it.copy(ui = UiState.Error(result.message)) }
            }
        }
    }
}
