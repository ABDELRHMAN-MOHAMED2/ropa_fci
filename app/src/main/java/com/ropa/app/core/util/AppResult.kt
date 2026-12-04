package com.ropa.app.core.util

/**
 * Generic result type used by every repository call.
 * Success carries data, Error carries a user-facing [UiMessage] (never a raw
 * server string - messages are resolved from resources so AR + EN both work).
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: UiMessage, val cause: Throwable? = null) : AppResult<Nothing>
    data class Failure(val message: UiMessage, val cause: Throwable? = null) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
    is AppResult.Failure -> this
}

fun <T> AppResult<T>.getOrNull(): T? = (this as? AppResult.Success)?.data
