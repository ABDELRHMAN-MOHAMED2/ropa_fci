package com.ropa.app.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.core.util.Validators
import com.ropa.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Forgot-password step 1 (screen 05 Forgot Password, node 171:1252). */
@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    data class FormState(
        val email: String = "",
        val emailError: UiMessage? = null,
        val formError: UiMessage? = null,
        val sending: Boolean = false,
        val sent: Boolean = false,
    )

    private val _state = MutableStateFlow(FormState())
    val state = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update {
        it.copy(email = value, emailError = null, formError = null, sent = false)
    }

    fun submit() {
        val current = _state.value
        if (current.sending) return

        val emailError = Validators.email(current.email)
        if (emailError != null) {
            _state.update { it.copy(emailError = emailError) }
            return
        }

        _state.update { it.copy(sending = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.requestPasswordReset(current.email.trim())) {
                is AppResult.Success ->
                    _state.update { it.copy(sending = false, sent = true) }

                is AppResult.Error ->
                    _state.update { it.copy(sending = false, formError = result.message) }

                is AppResult.Failure ->
                    _state.update { it.copy(sending = false, formError = result.message) }
            }
        }
    }

    fun onNavigated() = _state.update { it.copy(sent = false) }
}
