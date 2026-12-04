package com.ropa.app.data.remote

import com.ropa.app.R
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.session.Role
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Built-in fake backend: lets Ropa run end-to-end with ZERO paid services
 * (brief: free/trials only). Seed accounts match the ones documented in
 * README.md; they live here (client-side demo), NOT in any production
 * config. The real Supabase implementation replaces this as soon as
 * `supabase.url` is set in local.properties.
 */
@Singleton
class FakeAuthRemoteDataSource @Inject constructor() : AuthRemoteDataSource {

    override val demoOtp: String = "1234"

    private data class FakeUser(
        val id: String,
        val name: String,
        val email: String,
        var password: String,
        val role: Role,
    )

    private val users = linkedMapOf(
        "user@ropa.com" to FakeUser("fake-user-1", "Nour Ahmed", "user@ropa.com", "111222333", Role.USER),
        "admin@ropa.com" to FakeUser("fake-admin-1", "Ahmed Farouk", "admin@ropa.com", "111222333", Role.ADMIN),
        "superadmin@ropa.com" to FakeUser("fake-sa-1", "Ropa Operations", "superadmin@ropa.com", "111222333", Role.SUPER_ADMIN),
    )

    private var nextId = 100
    private val pendingOtp = mutableMapOf<String, String>()

    private fun normalize(email: String) = email.trim().lowercase()

    private fun sessionFor(user: FakeUser) = RemoteSession(
        userId = user.id,
        email = user.email,
        name = user.name,
        accessToken = "fake-access-${user.id}",
        refreshToken = "fake-refresh-${user.id}",
    )

    override suspend fun signIn(email: String, password: String): AppResult<RemoteSession> {
        delay(NETWORK_DELAY_MS)
        val user = users[normalize(email)]
            ?: return AppResult.Error(UiMessage.res(R.string.error_invalid_credentials))
        if (user.password != password) {
            return AppResult.Error(UiMessage.res(R.string.error_invalid_credentials))
        }
        return AppResult.Success(sessionFor(user))
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): AppResult<RemoteSession> {
        delay(NETWORK_DELAY_MS)
        val key = normalize(email)
        if (users.containsKey(key)) {
            return AppResult.Error(UiMessage.res(R.string.error_email_taken))
        }
        val user = FakeUser("fake-${nextId++}", name.trim(), key, password, Role.USER)
        users[key] = user
        return AppResult.Success(sessionFor(user))
    }

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> {
        delay(NETWORK_DELAY_MS)
        pendingOtp[normalize(email)] = demoOtp
        return AppResult.Success(Unit)
    }

    override suspend fun verifyOtp(email: String, code: String): AppResult<RemoteSession> {
        delay(NETWORK_DELAY_MS)
        val key = normalize(email)
        val expected = pendingOtp[key] ?: demoOtp
        if (code != expected) {
            return AppResult.Error(UiMessage.res(R.string.error_otp_invalid))
        }
        val user = users[key]
            ?: return AppResult.Error(UiMessage.res(R.string.error_invalid_credentials))
        return AppResult.Success(sessionFor(user))
    }

    override suspend fun resetPassword(
        email: String,
        code: String,
        newPassword: String,
    ): AppResult<Unit> {
        val verified = verifyOtp(email, code)
        if (verified is AppResult.Error) return verified
        val user = users[normalize(email)]
            ?: return AppResult.Error(UiMessage.res(R.string.error_invalid_credentials))
        user.password = newPassword
        pendingOtp.remove(normalize(email))
        return AppResult.Success(Unit)
    }

    override suspend fun signOut(accessToken: String): AppResult<Unit> {
        delay(200)
        return AppResult.Success(Unit)
    }

    override suspend fun fetchRole(userId: String, accessToken: String): Role =
        users.values.firstOrNull { it.id == userId }?.role ?: Role.USER

    override suspend fun fetchBrandId(userId: String, accessToken: String): String? =
        users.values.firstOrNull { it.id == userId }?.takeIf { it.role == Role.ADMIN }
            ?.let { "brand_nour" }

    private companion object {
        const val NETWORK_DELAY_MS = 500L
    }
}
