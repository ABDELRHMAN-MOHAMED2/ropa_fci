package com.ropa.app.feature.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.Pricing
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Cart logic (features 6/7, Figma 186:2589): line quantities, removal and
 * the subtotal / shipping / total breakdown (shared [Pricing] rules).
 */
@HiltViewModel
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<CartItemEntity>> = UiState.Loading,
        val subtotal: Double = 0.0,
        val shipping: Double = 0.0,
        val total: Double = 0.0,
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data object Checkout : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 2)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            cartRepository.observeItems().collect { items ->
                val subtotal = items.sumOf { it.priceEgp * it.quantity }
                _state.update {
                    it.copy(
                        ui = UiState.Success(items),
                        subtotal = subtotal,
                        shipping = Pricing.shipping(subtotal),
                        total = Pricing.total(subtotal),
                    )
                }
            }
        }
    }

    fun increase(item: CartItemEntity) {
        setQuantity(item, item.quantity + 1)
    }

    fun decrease(item: CartItemEntity) {
        setQuantity(item, item.quantity - 1)
    }

    /** Sets an absolute quantity; 0 or less removes the line. */
    fun setQuantity(item: CartItemEntity, quantity: Int) {
        viewModelScope.launch {
            if (quantity <= 0) cartRepository.remove(item.id)
            else cartRepository.setQuantity(item.id, quantity)
        }
    }

    fun remove(item: CartItemEntity) {
        viewModelScope.launch { cartRepository.remove(item.id) }
    }

    fun checkout() {
        if (_state.value.isEmpty) return
        _events.tryEmit(Event.Checkout)
    }

    fun retry() {
        // Local-only data: re-render from Room (nothing can fail here).
        _state.update { it.copy(ui = UiState.Loading) }
        viewModelScope.launch {
            val items = cartRepository.snapshot()
            val subtotal = items.sumOf { it.priceEgp * it.quantity }
            _state.update {
                it.copy(
                    ui = UiState.Success(items),
                    subtotal = subtotal,
                    shipping = Pricing.shipping(subtotal),
                    total = Pricing.total(subtotal),
                )
            }
        }
    }
}
