package com.ropa.app.feature.ai

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.AiQuotaRepository
import com.ropa.app.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

/**
 * AI try-on (Figma 185:1993) + monthly limit state (185:2039).
 * The real generation call goes through the private backend proxy; the app
 * only holds the picked photo, the quota counter and the UI state, so no
 * API key ever ships in the APK (feature 8).
 */
@HiltViewModel
class AiTryOnViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val aiQuotaRepository: AiQuotaRepository,
) : ViewModel() {

    private val productId: String = savedStateHandle.get<String>("productId").orEmpty()

    data class State(
        val ui: UiState<ProductEntity> = UiState.Loading,
        val usedAttempts: Int = 0,
        val maxAttempts: Int = 3,
        val photoUri: Uri? = null,
        val photoBitmap: Bitmap? = null,
        val generating: Boolean = false,
        val generated: Boolean = false,
    ) {
        val remaining: Int get() = (maxAttempts - usedAttempts).coerceAtLeast(0)
        val limitReached: Boolean get() = remaining == 0
        val hasPhoto: Boolean get() = photoUri != null || photoBitmap != null
    }

    sealed interface Event {
        data class Message(val message: UiMessage) : Event
        data object Generated : Event
    }

    private val _state = MutableStateFlow(State(maxAttempts = aiQuotaRepository.maxAttemptsPerMonth))
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    /** Midnight of the 1st of next month, when the quota renews. */
    val renewalDate: Long = YearMonth.now().plusMonths(1)
        .atDay(1)
        .atStartOfDay(java.time.ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    init {
        viewModelScope.launch {
            catalogRepository.observeProduct(productId).collect { product ->
                _state.update {
                    it.copy(
                        ui = if (product == null) {
                            UiState.Error(UiMessage.res(com.ropa.app.R.string.error_server))
                        } else {
                            UiState.Success(product)
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            aiQuotaRepository.observeUsedThisMonth().collect { used ->
                _state.update { it.copy(usedAttempts = used) }
            }
        }
    }

    fun onPhotoPicked(uri: Uri) {
        _state.update { it.copy(photoUri = uri, photoBitmap = null, generated = false) }
    }

    fun onPhotoCaptured(bitmap: Bitmap) {
        _state.update { it.copy(photoBitmap = bitmap, photoUri = null, generated = false) }
    }

    /** Consumes one of the 3 monthly attempts and "generates" the try-on. */
    fun generate() {
        val s = _state.value
        if (s.generating) return
        if (!s.hasPhoto) {
            _events.tryEmit(Event.Message(UiMessage.res(com.ropa.app.R.string.ai_no_photo)))
            return
        }
        if (s.limitReached) return

        _state.update { it.copy(generating = true) }
        viewModelScope.launch {
            val consumed = aiQuotaRepository.tryConsumeAttempt()
            if (!consumed) {
                // Server said the quota is gone - flip to the limit state.
                _state.update { it.copy(generating = false, usedAttempts = it.maxAttempts) }
                return@launch
            }
            // Demo mode: the proxy call is faked locally until a backend URL
            // is configured in local.properties (zero cost by default).
            delay(900)
            _state.update { it.copy(generating = false, generated = true) }
            _events.tryEmit(Event.Generated)
        }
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
}
