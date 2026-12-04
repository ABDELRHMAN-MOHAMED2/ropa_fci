package com.ropa.app.feature.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.Pricing
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.Validators
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Checkout logic (Figma 186:2520): validates the delivery form, snapshots
 * the cart into an order and emits the navigation event with the new id.
 */
@HiltViewModel
class CheckoutViewModel @Inject constructor(
    private val cartRepository: CartRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class State(
        val name: String = "",
        val address: String = "",
        val phone: String = "",
        val paymentMethod: String = PAYMENT_CASH, // cash | card
        val nameError: UiMessage? = null,
        val addressError: UiMessage? = null,
        val phoneError: UiMessage? = null,
        val total: Double = 0.0,
        val placing: Boolean = false,
        val cartEmpty: Boolean = false,
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data class OrderPlaced(val orderId: String) : Event
    }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val items = cartRepository.snapshot()
            val subtotal = items.sumOf { it.priceEgp * it.quantity }
            _state.update {
                it.copy(total = Pricing.total(subtotal), cartEmpty = items.isEmpty())
            }
        }
    }

    fun onName(value: String) = _state.update { it.copy(name = value, nameError = null) }

    fun onAddress(value: String) = _state.update { it.copy(address = value, addressError = null) }

    fun onPhone(value: String) = _state.update { it.copy(phone = value, phoneError = null) }

    fun onPaymentSelected(method: String) = _state.update { it.copy(paymentMethod = method) }

    /** Codes are not validated server-side in demo mode - always rejected. */
    fun applyDiscount(@Suppress("UNUSED_PARAMETER") code: String) {
        _events.tryEmit(
            Event.Message(UiMessage.res(com.ropa.app.R.string.checkout_discount_invalid)),
        )
    }

    fun placeOrder() {
        val s = _state.value
        if (s.placing) return

        val nameError = Validators.name(s.name)
        val addressError = if (s.address.isBlank()) {
            UiMessage.res(com.ropa.app.R.string.checkout_error_address)
        } else {
            null
        }
        val phoneError = Validators.phone(s.phone)
        if (nameError != null || addressError != null || phoneError != null) {
            _state.update { it.copy(nameError = nameError, addressError = addressError, phoneError = phoneError) }
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.checkout_error_address)))
            return
        }

        _state.update { it.copy(placing = true) }
        viewModelScope.launch {
            val cart = cartRepository.snapshot()
            if (cart.isEmpty()) {
                _state.update { it.copy(placing = false, cartEmpty = true) }
                _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.cart_empty_title)))
                return@launch
            }
            val order = orderRepository.placeOrder(
                cartItems = cart,
                addressLine = s.address.trim(),
                city = "",
                phone = s.phone.trim(),
                paymentMethod = s.paymentMethod,
            )
            _state.update { it.copy(placing = false) }
            _events.tryEmit(Event.OrderPlaced(order.id))
        }
    }

    fun retry() {
        placeOrder()
    }

    private companion object {
        const val PAYMENT_CASH = "cash"
    }
}
