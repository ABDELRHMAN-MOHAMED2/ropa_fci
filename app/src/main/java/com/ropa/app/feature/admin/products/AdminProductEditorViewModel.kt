package com.ropa.app.feature.admin.products

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** Publish a product (13:4069) or send it for approval (14:4531). */
@HiltViewModel
class AdminProductEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val productId: String = savedStateHandle.get<String>("productId").orEmpty()
    private val pending: Boolean = savedStateHandle.get<Boolean>("pending") ?: false

    data class State(
        val name: String = "",
        val price: String = "",
        val oldPrice: String = "",
        val stock: String = "",
        val sizes: String = "",
        val category: String = "",
        val description: String = "",
        val nameError: UiMessage? = null,
        val priceError: UiMessage? = null,
        val stockError: UiMessage? = null,
        val saving: Boolean = false,
        val isEdit: Boolean = false,
    )

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data object Saved : Event
    }

    private val _state = MutableStateFlow(State(isEdit = productId.isNotBlank()))
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    init {
        if (productId.isNotBlank()) {
            viewModelScope.launch {
                val product = catalogRepository.observeProduct(productId).first() ?: return@launch
                _state.update {
                    it.copy(
                        name = product.name,
                        price = product.priceEgp.toString(),
                        oldPrice = product.oldPriceEgp?.toString().orEmpty(),
                        stock = product.stock.toString(),
                        sizes = product.sizes.joinToString(","),
                        category = product.category,
                        description = product.description.orEmpty(),
                    )
                }
            }
        }
    }

    fun onName(value: String) = _state.update { it.copy(name = value, nameError = null) }

    fun onPrice(value: String) = _state.update { it.copy(price = value, priceError = null) }

    fun onOldPrice(value: String) = _state.update { it.copy(oldPrice = value) }

    fun onStock(value: String) = _state.update { it.copy(stock = value, stockError = null) }

    fun onSizes(value: String) = _state.update { it.copy(sizes = value) }

    fun onCategory(value: String) = _state.update { it.copy(category = value) }

    fun onDescription(value: String) = _state.update { it.copy(description = value) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val price = s.price.toDoubleOrNull()
        val stock = s.stock.toIntOrNull()
        val nameError = if (s.name.isBlank()) {
            UiMessage.res(com.ropa.app.R.string.error_name_required)
        } else null
        val priceError = if (price == null || price <= 0.0) {
            UiMessage.res(com.ropa.app.R.string.admin_error_price)
        } else null
        val stockError = if (stock == null || stock < 0) {
            UiMessage.res(com.ropa.app.R.string.admin_error_stock)
        } else null
        if (nameError != null || priceError != null || stockError != null) {
            _state.update { it.copy(nameError = nameError, priceError = priceError, stockError = stockError) }
            return
        }

        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val session = authRepository.session.first()
            val brandId = session?.brandId.orEmpty()
            val existing = if (productId.isNotBlank()) {
                catalogRepository.observeProduct(productId).first()
            } else null
            val product = ProductEntity(
                id = productId.ifBlank { UUID.randomUUID().toString() },
                brandId = brandId,
                brandName = existing?.brandName.orEmpty(),
                name = s.name.trim(),
                description = s.description.takeIf { it.isNotBlank() },
                priceEgp = price!!,
                oldPriceEgp = s.oldPrice.toDoubleOrNull().takeIf { it != null && it > price },
                category = s.category.trim().ifBlank { "other" },
                sizes = s.sizes.split(",").map { it.trim() }.filter { it.isNotBlank() },
                stock = stock!!,
                isApproved = !pending,
                updatedAt = System.currentTimeMillis(),
            )
            catalogRepository.saveProduct(product)
            _state.update { it.copy(saving = false) }
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.admin_saved)))
            _events.tryEmit(Event.Saved)
        }
    }
}
