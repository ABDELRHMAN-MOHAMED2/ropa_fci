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

/**
 * Sign-in logic (feature 1: auth/roles). Validation + repository call live
 * here - the fragment only renders state.
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    data class FormState(
        val email: String = "",
        val password: String = "",
        val emailError: UiMessage? = null,
        val passwordError: UiMessage? = null,
        val formError: UiMessage? = null,
        val submitting: Boolean = false,
        val done: Boolean = false,
    )

    private val _state = MutableStateFlow(FormState())
    val state = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update {
        it.copy(email = value, emailError = null, formError = null)
    }

    fun onPasswordChange(value: String) = _state.update {
        it.copy(password = value, passwordError = null, formError = null)
    }

    fun submit() {
        val current = _state.value
        if (current.submitting) return

        val emailError = Validators.email(current.email)
        val passwordError = Validators.password(current.password)
        if (emailError != null || passwordError != null) {
            _state.update {
                it.copy(emailError = emailError, passwordError = passwordError)
            }
            return
        }

        _state.update { it.copy(submitting = true, formError = null) }
        viewModelScope.launch {
            when (val result = authRepository.signIn(current.email.trim(), current.password)) {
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
