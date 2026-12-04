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

/** New-password step (screen 07, node 172:1320). */
@HiltViewModel
class NewPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    data class FormState(
        val password: String = "",
        val confirmation: String = "",
        val passwordError: UiMessage? = null,
        val confirmationError: UiMessage? = null,
        val formError: UiMessage? = null,
        val submitting: Boolean = false,
        val done: Boolean = false,
    )

    private val _state = MutableStateFlow(FormState())
    val state = _state.asStateFlow()

    fun onPasswordChange(value: String) = _state.update {
        it.copy(password = value, passwordError = null, formError = null)
    }

    fun onConfirmationChange(value: String) = _state.update {
        it.copy(confirmation = value, confirmationError = null, formError = null)
    }

    fun submit(email: String, code: String) {
        val current = _state.value
        if (current.submitting) return

        val passwordError = Validators.passwordWithRules(current.password)
        val confirmationError =
            Validators.passwordConfirmation(current.password, current.confirmation)
        if (passwordError != null || confirmationError != null) {
            _state.update {
                it.copy(passwordError = passwordError, confirmationError = confirmationError)
            }
            return
        }

        _state.update { it.copy(submitting = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.resetPassword(email, code, current.password)) {
                is AppResult.Success ->
                    _state.update { it.copy(submitting = false, done = true) }

                is AppResult.Error ->
                    _state.update { it.copy(submitting = false, formError = result.message) }

                is AppResult.Failure ->
                    _state.update { it.copy(submitting = false, formError = result.message) }
            }
        }
    }

    fun onNavigated() = _state.update { it.copy(done = false) }
}
