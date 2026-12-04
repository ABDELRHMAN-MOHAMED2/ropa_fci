package com.ropa.app.feature.superadmin.brands

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Brands directory (flow 47:1131): approve, suspend, feature and remove. */
@HiltViewModel
class SaBrandsViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    data class State(
        val ui: UiState<List<BrandEntity>> = UiState.Success(emptyList()),
    ) {
        val isEmpty: Boolean get() = (ui as? UiState.Success)?.data.isNullOrEmpty()
    }

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data class OpenBrand(val brandId: String) : Event
    }

    enum class Action { APPROVE, SUSPEND, FEATURE, REMOVE, OPEN }

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 5)
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            catalogRepository.observeBrands().collect { brands ->
                _state.update { it.copy(ui = UiState.Success(brands.sortedBy { b -> b.name })) }
            }
        }
    }

    fun onAction(brand: BrandEntity, action: Action) {
        if (action == Action.OPEN) {
            _events.tryEmit(Event.OpenBrand(brand.id))
            return
        }
        viewModelScope.launch {
            when (action) {
                Action.APPROVE ->
                    catalogRepository.saveBrand(brand.copy(isApproved = true, isSuspended = false))
                Action.SUSPEND ->
                    catalogRepository.saveBrand(brand.copy(isSuspended = !brand.isSuspended))
                Action.FEATURE ->
                    catalogRepository.saveBrand(brand.copy(featured = !brand.featured))
                Action.REMOVE -> {
                    // Remove the brand and its catalog together (flow 35:6755).
                    catalogRepository.observeProducts().first()
                        .filter { it.brandId == brand.id }
                        .forEach { catalogRepository.deleteProduct(it.id) }
                    catalogRepository.deleteBrand(brand.id)
                }
                Action.OPEN -> Unit
            }
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.admin_saved)))
        }
    }

    fun retry() {
        _state.update { it.copy(ui = UiState.Loading) }
    }
}
