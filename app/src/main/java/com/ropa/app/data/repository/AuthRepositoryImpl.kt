package com.ropa.app.data.repository

import com.ropa.app.core.util.AppResult
import com.ropa.app.data.local.RopaDatabase
import com.ropa.app.data.remote.AuthRemoteDataSource
import com.ropa.app.data.remote.AuthTokenProvider
import com.ropa.app.data.remote.RemoteSession
import com.ropa.app.data.session.Role
import com.ropa.app.data.session.SessionManager
import com.ropa.app.data.session.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val remote: AuthRemoteDataSource,
    private val sessionManager: SessionManager,
    private val tokenProvider: AuthTokenProvider,
    private val database: RopaDatabase,
) : AuthRepository {

    override val session: Flow<UserSession?> = sessionManager.session

    override val demoOtp: String? get() = remote.demoOtp

    private suspend fun activate(remoteSession: RemoteSession): AppResult<UserSession> {
        // Role comes from the backend, never from the client UI.
        val role: Role = remote.fetchRole(remoteSession.userId, remoteSession.accessToken)
        val session = UserSession(
            userId = remoteSession.userId,
            email = remoteSession.email,
            name = remoteSession.name,
            role = role,
            accessToken = remoteSession.accessToken,
            refreshToken = remoteSession.refreshToken,
            brandId = remote.fetchBrandId(remoteSession.userId, remoteSession.accessToken),
        )
        sessionManager.save(session)
        tokenProvider.accessToken = session.accessToken
        return AppResult.Success(session)
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): AppResult<UserSession> = when (val result = remote.signIn(email, password)) {
        is AppResult.Success -> activate(result.data)
        is AppResult.Error -> result
        is AppResult.Failure -> result
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): AppResult<UserSession> = when (val result = remote.signUp(name, email, password)) {
        is AppResult.Success -> activate(result.data)
        is AppResult.Error -> result
        is AppResult.Failure -> result
    }

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> =
        remote.requestPasswordReset(email)

    override suspend fun verifyOtp(
        email: String,
        code: String,
    ): AppResult<UserSession> = when (val result = remote.verifyOtp(email, code)) {
        is AppResult.Success -> activate(result.data)
        is AppResult.Error -> result
        is AppResult.Failure -> result
    }

    override suspend fun confirmOtp(email: String, code: String): AppResult<Unit> =
        when (val result = remote.verifyOtp(email, code)) {
            is AppResult.Success -> AppResult.Success(Unit) // session deliberately discarded
            is AppResult.Error -> result
            is AppResult.Failure -> result
        }

    override suspend fun resetPassword(
        email: String,
        code: String,
        newPassword: String,
    ): AppResult<Unit> = remote.resetPassword(email, code, newPassword)

    override suspend fun signOut(): AppResult<Unit> {
        val current = sessionManager.session.first()
        val remoteResult = current?.accessToken?.let { remote.signOut(it) }
            ?: AppResult.Success(Unit)
        // Always clear local state - even if the network call failed.
        sessionManager.clear()
        tokenProvider.clear()
        clearUserScopedCache()
        return if (remoteResult is AppResult.Failure) remoteResult else AppResult.Success(Unit)
    }

    override suspend fun deleteAccount(): AppResult<Unit> {
        signOut()
        return AppResult.Success(Unit)
    }

    override suspend fun warmUp() {
        val current = sessionManager.session.first()
        tokenProvider.accessToken = current?.accessToken
    }

    private suspend fun clearUserScopedCache() {
        database.cartDao().clear()
        database.favoriteDao().clear()
        database.compareDao().clear()
        database.orderDao().clear()
        database.aiUsageDao().clear()
    }
}
