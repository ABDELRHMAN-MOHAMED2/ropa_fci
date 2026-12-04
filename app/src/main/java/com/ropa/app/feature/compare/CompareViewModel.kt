package com.ropa.app.feature.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.CompareRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Compare screen (Figma 186:3242): up to 3 products side by side. The cap
 * is owned by [CompareRepository], never by the fragment.
 */
@HiltViewModel
class CompareViewModel @Inject constructor(
    private val compareRepository: CompareRepository,
    private val cartRepository: CartRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<ProductEntity>> = UiState.Loading,
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data object OpenSearch : Event
        data object AddedToCart : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            compareRepository.observeCompareProducts().collect { products ->
                _state.update { it.copy(ui = UiState.Success(products)) }
            }
        }
    }

    fun remove(productId: String) {
        viewModelScope.launch { compareRepository.remove(productId) }
    }

    fun clear() {
        viewModelScope.launch { compareRepository.clear() }
    }

    fun addToCart(product: ProductEntity) {
        viewModelScope.launch {
            cartRepository.add(product, product.sizes.firstOrNull(), null)
            _events.tryEmit(Event.AddedToCart)
        }
    }

    fun onBrowseClick() {
        _events.tryEmit(Event.OpenSearch)
    }

    fun retry() {
        // Room-only read: the flow above re-emits automatically.
    }
}
