package com.ropa.app.data.remote

import com.ropa.app.BuildConfig
import com.ropa.app.core.util.AppResult
import com.ropa.app.data.session.Role
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Picks the active backend once, at injection time:
 *  - built-in fake (default, zero cost, seed accounts documented in README),
 *  - Supabase GoTrue when `supabase.url` is set in local.properties.
 */
@Singleton
class BackendSelector @Inject constructor(
    fake: FakeAuthRemoteDataSource,
    real: SupabaseAuthRemoteDataSource,
) : AuthRemoteDataSource {

    private val delegate: AuthRemoteDataSource =
        if (BuildConfig.USE_FAKE_BACKEND || BuildConfig.SUPABASE_URL.isBlank()) fake else real

    override val demoOtp: String? get() = delegate.demoOtp

    override suspend fun signIn(email: String, password: String): AppResult<RemoteSession> =
        delegate.signIn(email, password)

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): AppResult<RemoteSession> = delegate.signUp(name, email, password)

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> =
        delegate.requestPasswordReset(email)

    override suspend fun verifyOtp(email: String, code: String): AppResult<RemoteSession> =
        delegate.verifyOtp(email, code)

    override suspend fun resetPassword(
        email: String,
        code: String,
        newPassword: String,
    ): AppResult<Unit> = delegate.resetPassword(email, code, newPassword)

    override suspend fun signOut(accessToken: String): AppResult<Unit> =
        delegate.signOut(accessToken)

    override suspend fun fetchRole(userId: String, accessToken: String): Role =
        delegate.fetchRole(userId, accessToken)

    override suspend fun fetchBrandId(userId: String, accessToken: String): String? =
        delegate.fetchBrandId(userId, accessToken)
}
