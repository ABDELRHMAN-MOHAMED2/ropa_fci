package com.ropa.app.core.util

import com.ropa.app.R

/**
 * Input validation with AR + EN error messages (quality bar of the brief).
 * Pure Kotlin - unit tested without Android; errors are resource ids so the
 * right language is chosen at render time.
 */
object Validators {

    const val MIN_PASSWORD_LENGTH = 8
    const val OTP_LENGTH = 4

    private val EMAIL_REGEX =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** Egyptian mobile numbers: 010/011/012/015 + 8 digits. */
    private val PHONE_REGEX = Regex("^01[0125][0-9]{8}$")

    fun email(value: String): UiMessage? = when {
        value.isBlank() -> UiMessage.res(R.string.error_email_required)
        !EMAIL_REGEX.matches(value.trim()) -> UiMessage.res(R.string.error_email_invalid)
        else -> null
    }

    fun password(value: String): UiMessage? = when {
        value.isBlank() -> UiMessage.res(R.string.error_password_required)
        value.length < MIN_PASSWORD_LENGTH -> UiMessage.res(R.string.error_password_short)
        else -> null
    }

    fun passwordConfirmation(password: String, confirmation: String): UiMessage? = when {
        password != confirmation -> UiMessage.res(R.string.error_passwords_mismatch)
        else -> password(confirmation)
    }

    fun passwordWithRules(value: String): UiMessage? {
        val base = password(value) ?: return if (value.any { it.isDigit() } && value.any { it.isLetter() }) {
            null
        } else {
            UiMessage.res(R.string.error_password_weak)
        }
        return base
    }

    fun name(value: String): UiMessage? =
        if (value.isBlank()) UiMessage.res(R.string.error_name_required) else null

    fun otp(value: String): UiMessage? = when {
        value.length != OTP_LENGTH -> UiMessage.res(R.string.error_otp_incomplete)
        !value.all { it.isDigit() } -> UiMessage.res(R.string.error_otp_invalid)
        else -> null
    }

    fun phone(value: String): UiMessage? = when {
        value.isBlank() -> UiMessage.res(R.string.error_phone_invalid)
        !PHONE_REGEX.matches(value.trim()) -> UiMessage.res(R.string.error_phone_invalid)
        else -> null
    }
}
