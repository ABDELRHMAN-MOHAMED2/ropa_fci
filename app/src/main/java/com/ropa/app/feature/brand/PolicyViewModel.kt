package com.ropa.app.feature.brand

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.R
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * Seller policy page. Uses the brand's own policy text when published,
 * otherwise the platform copy (policy_body_*), so both entry points
 * (Account and Brand profile) show the same design and behaviour.
 * Strings stay as resource ids + args: the ViewModel never holds a Context.
 */
@HiltViewModel
class PolicyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val brandId: String = savedStateHandle.get<String>("brandId").orEmpty()
    private val requestedType: String = savedStateHandle.get<String>("type").orEmpty()

    enum class Type { SHIPPING, RETURNS, PRIVACY }

    data class State(
        val ui: UiState<Type> = UiState.Loading,
        val type: Type = Type.SHIPPING,
        @StringRes val titleRes: Int = R.string.policy_shipping,
        @StringRes val bodyRes: Int = R.string.policy_body_shipping,
        val customBody: String? = null,
        val updatedArg: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            catalogRepository.observeBrand(brandId).collect { brand ->
                val type = typeOf(requestedType)
                _state.update {
                    it.copy(
                        ui = UiState.Success(type),
                        type = type,
                        titleRes = titleOf(type),
                        bodyRes = bodyOf(type),
                        customBody = customBodyOf(type, brand),
                        updatedArg = updatedOf(brand),
                    )
                }
            }
        }
    }

    fun switchType(type: Type) {
        _state.update {
            it.copy(
                type = type,
                ui = UiState.Success(type),
                titleRes = titleOf(type),
                bodyRes = bodyOf(type),
                customBody = null,
            )
        }
    }

    fun retry() {
        // Room-only read: the flow above re-emits automatically.
    }

    private fun typeOf(value: String): Type = when (value.lowercase(Locale.ROOT)) {
        "returns", "returns_exchanges", "refund" -> Type.RETURNS
        "privacy", "data" -> Type.PRIVACY
        else -> Type.SHIPPING
    }

    @StringRes
    private fun titleOf(type: Type): Int = when (type) {
        Type.SHIPPING -> R.string.policy_shipping
        Type.RETURNS -> R.string.policy_returns
        Type.PRIVACY -> R.string.policy_privacy
    }

    @StringRes
    private fun bodyOf(type: Type): Int = when (type) {
        Type.SHIPPING -> R.string.policy_body_shipping
        Type.RETURNS -> R.string.policy_body_returns
        Type.PRIVACY -> R.string.policy_body_privacy
    }

    private fun customBodyOf(type: Type, brand: BrandEntity?): String? {
        val value = when (type) {
            Type.SHIPPING -> brand?.policyShipping
            Type.RETURNS -> brand?.policyReturns
            Type.PRIVACY -> brand?.policyPrivacy
        }
        return value?.takeIf { it.isNotBlank() }
    }

    private fun updatedOf(brand: BrandEntity?): String? {
        val timestamp = brand?.updatedAt?.takeIf { it > 0L } ?: return null
        return java.text.DateFormat.getDateInstance(
            java.text.DateFormat.MEDIUM,
            Locale.getDefault(),
        ).format(java.util.Date(timestamp))
    }
}
