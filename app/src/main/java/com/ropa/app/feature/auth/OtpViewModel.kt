package com.ropa.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.Validators
import com.ropa.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * OTP screen (06 Verify code, node 171:1282): 4 boxes + resend countdown.
 * Verifies WITHOUT activating a session (confirmOtp) so the forgot-password
 * flow can continue to "New password".
 */
@HiltViewModel
class OtpViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    data class FormState(
        val email: String = "",
        val code: String = "",
        val codeError: UiMessage? = null,
        val formError: UiMessage? = null,
        val verifying: Boolean = false,
        val resending: Boolean = false,
        val resendIn: Int = 0,
        val verified: Boolean = false,
        /** Demo OTP (fake backend only) so the flow is testable out of the box. */
        val demoOtp: String? = null,
    )

    private val _state = MutableStateFlow(FormState())
    val state = _state.asStateFlow()

    private var countdownJob: Job? = null

    fun start(email: String) {
        if (_state.value.email == email) return
        _state.update { it.copy(email = email, demoOtp = authRepository.demoOtp) }
        startCountdown(RESEND_SECONDS)
    }

    fun onCodeChange(value: String) = _state.update {
        it.copy(code = value.filter { ch -> ch.isDigit() }.take(Validators.OTP_LENGTH),
            codeError = null,
            formError = null)
    }

    fun verify() {
        val current = _state.value
        if (current.verifying) return

        val codeError = Validators.otp(current.code)
        if (codeError != null) {
            _state.update { it.copy(codeError = codeError) }
            return
        }

        _state.update { it.copy(verifying = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.confirmOtp(current.email, current.code)) {
                is AppResult.Success ->
                    _state.update { it.copy(verifying = false, verified = true) }

                is AppResult.Error ->
                    _state.update { it.copy(verifying = false, formError = result.message) }

                is AppResult.Failure ->
                    _state.update { it.copy(verifying = false, formError = result.message) }
            }
        }
    }

    fun resend() {
        val current = _state.value
        if (current.resending || current.resendIn > 0) return

        _state.update { it.copy(resending = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.requestPasswordReset(current.email)) {
                is AppResult.Success -> {
                    _state.update { it.copy(resending = false) }
                    startCountdown(RESEND_SECONDS)
                }

                is AppResult.Error ->
                    _state.update { it.copy(resending = false, formError = result.message) }

                is AppResult.Failure ->
                    _state.update { it.copy(resending = false, formError = result.message) }
            }
        }
    }

    fun onNavigated() = _state.update { it.copy(verified = false) }

    private fun startCountdown(seconds: Int) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (remaining in seconds downTo 1) {
                _state.update { it.copy(resendIn = remaining) }
                delay(1_000)
            }
            _state.update { it.copy(resendIn = 0) }
        }
    }

    companion object {
        const val RESEND_SECONDS = 60
    }
}
