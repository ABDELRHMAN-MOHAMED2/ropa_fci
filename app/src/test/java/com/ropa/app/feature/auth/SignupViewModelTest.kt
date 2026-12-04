package com.ropa.app.feature.auth

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.session.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Sign-up rules: every field validated first, confirmation must match,
 * and a successful sign-up marks the form done (the session flow then
 * drives the navigation graph swap).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SignupViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeAuthRepository(
        private val result: AppResult<UserSession>,
    ) : AuthRepository {
        var signUpCalls = 0
        override val session: Flow<UserSession?> = MutableStateFlow(null)
        override val demoOtp: String? = null

        override suspend fun signIn(email: String, password: String) =
            AppResult.Failure(UiMessage.res(com.ropa.app.R.string.error_generic))

        override suspend fun signUp(
            name: String,
            email: String,
            password: String,
        ): AppResult<UserSession> {
            signUpCalls++
            return result
        }

        override suspend fun requestPasswordReset(email: String) = AppResult.Success(Unit)

        override suspend fun verifyOtp(email: String, code: String) =
            AppResult.Failure(UiMessage.res(com.ropa.app.R.string.error_generic))

        override suspend fun confirmOtp(email: String, code: String) = AppResult.Success(Unit)

        override suspend fun resetPassword(
            email: String,
            code: String,
            newPassword: String,
        ) = AppResult.Success(Unit)

        override suspend fun signOut() = AppResult.Success(Unit)

        override suspend fun deleteAccount() = AppResult.Success(Unit)

        override suspend fun warmUp() = Unit
    }

    private val session = UserSession("u2", "salma@ropa.com", "Salma", com.ropa.app.data.session.Role.USER)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `mismatched confirmation blocks sign up`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(session))
        val vm = SignupViewModel(repo)

        vm.onNameChange("Salma")
        vm.onEmailChange("salma@ropa.com")
        vm.onPasswordChange("Ropa12345")
        vm.onConfirmationChange("111222334")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signUpCalls).isEqualTo(0)
        assertThat(vm.state.value.confirmationError).isNotNull()
    }

    @Test
    fun `missing name blocks sign up`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(session))
        val vm = SignupViewModel(repo)

        vm.onNameChange("")
        vm.onEmailChange("salma@ropa.com")
        vm.onPasswordChange("Ropa12345")
        vm.onConfirmationChange("Ropa12345")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signUpCalls).isEqualTo(0)
        assertThat(vm.state.value.nameError).isNotNull()
    }

    @Test
    fun `valid form reaches the backend and completes`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(session))
        val vm = SignupViewModel(repo)

        vm.onNameChange("Salma")
        vm.onEmailChange("salma@ropa.com")
        vm.onPasswordChange("Ropa12345")
        vm.onConfirmationChange("Ropa12345")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signUpCalls).isEqualTo(1)
        assertThat(vm.state.value.done).isTrue()
        assertThat(vm.state.value.formError).isNull()
    }

    @Test
    fun `duplicate e-mail surfaces a form error`() = runTest {
        val repo = FakeAuthRepository(
            AppResult.Error(UiMessage.res(com.ropa.app.R.string.error_email_taken)),
        )
        val vm = SignupViewModel(repo)

        vm.onNameChange("Salma")
        vm.onEmailChange("user@ropa.com")
        vm.onPasswordChange("Ropa12345")
        vm.onConfirmationChange("Ropa12345")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signUpCalls).isEqualTo(1)
        assertThat(vm.state.value.formError).isNotNull()
        assertThat(vm.state.value.done).isFalse()
    }
}
