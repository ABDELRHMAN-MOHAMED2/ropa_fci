package com.ropa.app.core.util

/**
 * Screen state machine. Every screen in Ropa must be able to render
 * loading / empty / error / success (quality bar of the brief).
 */
sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: UiMessage) : UiState<Nothing>
}
