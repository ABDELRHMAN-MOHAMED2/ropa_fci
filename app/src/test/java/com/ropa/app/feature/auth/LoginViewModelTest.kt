package com.ropa.app.feature.auth

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.session.Role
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
 * Sign-in logic: field validation must short-circuit the repository call,
 * and every backend outcome must land in the right state field.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakeAuthRepository(
        private val result: AppResult<UserSession>,
    ) : AuthRepository {
        var signInCalls = 0
        override val session: Flow<UserSession?> = MutableStateFlow(null)
        override val demoOtp: String? = null

        override suspend fun signIn(email: String, password: String): AppResult<UserSession> {
            signInCalls++
            return result
        }

        override suspend fun signUp(
            name: String,
            email: String,
            password: String,
        ): AppResult<UserSession> = AppResult.Failure(UiMessage.res(com.ropa.app.R.string.error_generic))

        override suspend fun requestPasswordReset(email: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun verifyOtp(email: String, code: String): AppResult<UserSession> =
            AppResult.Failure(UiMessage.res(com.ropa.app.R.string.error_generic))

        override suspend fun confirmOtp(email: String, code: String): AppResult<Unit> =
            AppResult.Success(Unit)

        override suspend fun resetPassword(
            email: String,
            code: String,
            newPassword: String,
        ): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun warmUp() = Unit
    }

    private val successSession = UserSession(
        userId = "u1",
        email = "user@ropa.com",
        name = "Nour",
        role = Role.USER,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `invalid e-mail never reaches the repository`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(successSession))
        val vm = LoginViewModel(repo)

        vm.onEmailChange("not-an-email")
        vm.onPasswordChange("111222333")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signInCalls).isEqualTo(0)
        assertThat(vm.state.value.emailError).isNotNull()
        assertThat(vm.state.value.submitting).isFalse()
    }

    @Test
    fun `missing password is reported before any network call`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(successSession))
        val vm = LoginViewModel(repo)

        vm.onEmailChange("user@ropa.com")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signInCalls).isEqualTo(0)
        assertThat(vm.state.value.passwordError).isNotNull()
    }

    @Test
    fun `valid credentials mark the form done`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(successSession))
        val vm = LoginViewModel(repo)

        vm.onEmailChange("user@ropa.com")
        vm.onPasswordChange("111222333")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signInCalls).isEqualTo(1)
        assertThat(vm.state.value.done).isTrue()
        assertThat(vm.state.value.submitting).isFalse()
        assertThat(vm.state.value.formError).isNull()

        vm.onNavigated()
        assertThat(vm.state.value.done).isFalse()
    }

    @Test
    fun `backend failure surfaces as a form error`() = runTest {
        val repo = FakeAuthRepository(
            AppResult.Error(UiMessage.res(com.ropa.app.R.string.error_invalid_credentials)),
        )
        val vm = LoginViewModel(repo)

        vm.onEmailChange("user@ropa.com")
        vm.onPasswordChange("wrong-pass")
        vm.submit()
        advanceUntilIdle()

        assertThat(repo.signInCalls).isEqualTo(1)
        assertThat(vm.state.value.formError).isNotNull()
        assertThat(vm.state.value.done).isFalse()
        assertThat(vm.state.value.submitting).isFalse()
    }

    @Test
    fun `typing clears previous errors`() = runTest {
        val repo = FakeAuthRepository(AppResult.Success(successSession))
        val vm = LoginViewModel(repo)

        vm.onEmailChange("bad")
        vm.onPasswordChange("")
        vm.submit()
        advanceUntilIdle()
        assertThat(vm.state.value.emailError).isNotNull()

        vm.onEmailChange("user@ropa.com")
        assertThat(vm.state.value.emailError).isNull()
        assertThat(vm.state.value.formError).isNull()
    }
}
