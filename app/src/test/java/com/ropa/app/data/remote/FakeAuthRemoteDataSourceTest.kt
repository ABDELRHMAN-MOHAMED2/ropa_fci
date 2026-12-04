package com.ropa.app.data.remote

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.AppResult
import com.ropa.app.data.session.Role
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The built-in fake backend (zero-cost demo mode) must behave like the real
 * one: seed accounts, credential checks, duplicate e-mails and OTP flows.
 */
class FakeAuthRemoteDataSourceTest {

    private val backend = FakeAuthRemoteDataSource()

    // ---- Seed accounts ----

    @Test
    fun `seeded shopper account can sign in`() = runTest {
        val result = backend.signIn("user@ropa.com", "111222333")
        assertThat(result).isInstanceOf(AppResult.Success::class.java)
        val session = (result as AppResult.Success).data
        assertThat(session.email).isEqualTo("user@ropa.com")
        assertThat(backend.fetchRole(session.userId, session.accessToken)).isEqualTo(Role.USER)
    }

    @Test
    fun `seeded admin accounts route to their roles`() = runTest {
        val admin = backend.signIn("admin@ropa.com", "111222333") as AppResult.Success
        val superAdmin = backend.signIn("superadmin@ropa.com", "111222333") as AppResult.Success

        assertThat(backend.fetchRole(admin.data.userId, admin.data.accessToken))
            .isEqualTo(Role.ADMIN)
        assertThat(backend.fetchRole(superAdmin.data.userId, superAdmin.data.accessToken))
            .isEqualTo(Role.SUPER_ADMIN)
    }

    @Test
    fun `e-mail matching is case and whitespace insensitive`() = runTest {
        val result = backend.signIn("  USER@Ropa.COM ", "111222333")
        assertThat(result).isInstanceOf(AppResult.Success::class.java)
    }

    // ---- Failures ----

    @Test
    fun `unknown e-mail fails with an error`() = runTest {
        val result = backend.signIn("nobody@ropa.com", "111222333")
        assertThat(result).isInstanceOf(AppResult.Error::class.java)
    }

    @Test
    fun `wrong password fails with an error`() = runTest {
        val result = backend.signIn("user@ropa.com", "wrong-pass")
        assertThat(result).isInstanceOf(AppResult.Error::class.java)
    }

    @Test
    fun `signing up with an existing e-mail fails`() = runTest {
        val result = backend.signUp("Nour", "user@ropa.com", "111222333")
        assertThat(result).isInstanceOf(AppResult.Error::class.java)
    }

    // ---- Sign up ----

    @Test
    fun `new account signs in as a user`() = runTest {
        val result = backend.signUp("Salma", "salma@ropa.com", "111222333")
        assertThat(result).isInstanceOf(AppResult.Success::class.java)

        val session = (result as AppResult.Success).data
        assertThat(session.name).isEqualTo("Salma")
        assertThat(backend.fetchRole(session.userId, session.accessToken)).isEqualTo(Role.USER)

        // and can immediately sign in again
        assertThat(backend.signIn("salma@ropa.com", "111222333"))
            .isInstanceOf(AppResult.Success::class.java)
    }

    // ---- Password reset (OTP) ----

    @Test
    fun `password reset accepts the demo otp and rejects a wrong one`() = runTest {
        assertThat(backend.requestPasswordReset("user@ropa.com"))
            .isInstanceOf(AppResult.Success::class.java)

        assertThat(backend.confirmOtpViaReset("user@ropa.com", "0000"))
            .isInstanceOf(AppResult.Error::class.java)
        assertThat(backend.resetPassword("user@ropa.com", backend.demoOtp, "newpass123"))
            .isInstanceOf(AppResult.Success::class.java)

        // old password no longer works, new one does
        assertThat(backend.signIn("user@ropa.com", "111222333"))
            .isInstanceOf(AppResult.Error::class.java)
        assertThat(backend.signIn("user@ropa.com", "newpass123"))
            .isInstanceOf(AppResult.Success::class.java)
    }

    @Test
    fun `resetting with an unknown account fails`() = runTest {
        assertThat(backend.requestPasswordReset("ghost@ropa.com"))
            .isInstanceOf(AppResult.Success::class.java) // no account enumeration
        assertThat(backend.resetPassword("ghost@ropa.com", backend.demoOtp, "newpass123"))
            .isInstanceOf(AppResult.Error::class.java)
    }
}

/** Helper: verifyOtp without a session, expressed through the public API. */
private suspend fun FakeAuthRemoteDataSource.confirmOtpViaReset(
    email: String,
    code: String,
): AppResult<*> = verifyOtp(email, code)
