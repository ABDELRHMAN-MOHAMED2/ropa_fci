package com.ropa.app.data.remote

import com.google.gson.Gson
import com.ropa.app.R
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.NetworkMonitor
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.remote.dto.GoTrueError
import com.ropa.app.data.remote.dto.RecoverRequest
import com.ropa.app.data.remote.dto.SessionResponse
import com.ropa.app.data.remote.dto.SignUpRequest
import com.ropa.app.data.remote.dto.TokenRequest
import com.ropa.app.data.remote.dto.UpdatePasswordRequest
import com.ropa.app.data.remote.dto.VerifyRequest
import com.ropa.app.data.session.Role
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Real Supabase GoTrue implementation (free tier Auth + PostgREST).
 * Selected by the DI module when `supabase.url` is configured and
 * `supabase.useFake` is not "true".
 */
@Singleton
class SupabaseAuthRemoteDataSource @Inject constructor(
    private val authApi: SupabaseAuthApi,
    private val restApi: SupabaseRestApi,
    private val networkMonitor: NetworkMonitor,
    private val gson: Gson,
) : AuthRemoteDataSource {

    override val demoOtp: String? = null

    /** Runs a call, translating IO failures into a localized message. */
    private suspend fun <T, R> safe(
        call: suspend () -> Response<T>,
        transform: (Response<T>) -> AppResult<R>,
    ): AppResult<R> = try {
        transform(call())
    } catch (e: IOException) {
        AppResult.Error(UiMessage.res(R.string.error_network), e)
    }

    private fun <T> Response<T>.errorFrom(code: String?): UiMessage = when (code) {
        "invalid_credentials" -> UiMessage.res(R.string.error_invalid_credentials)
        "user_already_exists" -> UiMessage.res(R.string.error_email_taken)
        "otp_expired", "otp_not_found", "validation_failed" -> UiMessage.res(R.string.error_otp_invalid)
        "weak_password" -> UiMessage.res(R.string.error_password_weak)
        else -> UiMessage.res(R.string.error_server)
    }

    private fun <T> Response<T>.parseError(): UiMessage {
        val parsed = runCatching {
            gson.fromJson(errorBody()?.string(), GoTrueError::class.java)
        }.getOrNull()
        return errorFrom(parsed?.errorCode ?: parsed?.msg)
    }

    /** Success body -> RemoteSession (sign-up without confirmation returns no session). */
    private fun Response<SessionResponse>.toSession(): AppResult<RemoteSession> {
        if (!isSuccessful) return AppResult.Failure(parseError())
        val body = body() ?: return AppResult.Failure(UiMessage.res(R.string.error_server))
        val user = body.user
        val token = body.accessToken
        if (token.isNullOrBlank() || user?.id.isNullOrBlank()) {
            return AppResult.Failure(UiMessage.res(R.string.error_server))
        }
        return AppResult.Success(
            RemoteSession(
                userId = user.id.orEmpty(),
                email = user.email ?: "",
                name = user.metadata?.get("name") ?: "",
                accessToken = token,
                refreshToken = body.refreshToken ?: "",
            ),
        )
    }

    private fun offline(): AppResult.Error =
        AppResult.Error(UiMessage.res(R.string.error_network))

    override suspend fun signIn(
        email: String,
        password: String,
    ): AppResult<RemoteSession> {
        if (!networkMonitor.isOnlineNow()) return offline()
        return safe({ authApi.passwordGrant(TokenRequest(email.trim(), password)) }) { it.toSession() }
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): AppResult<RemoteSession> {
        if (!networkMonitor.isOnlineNow()) return offline()
        return safe({
            authApi.signUp(
                SignUpRequest(
                    email = email.trim(),
                    password = password,
                    data = mapOf("name" to name.trim()),
                ),
            )
        }) { it.toSession() }
    }

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> {
        if (!networkMonitor.isOnlineNow()) return offline()
        return safe({ authApi.recover(RecoverRequest(email.trim())) }) {
            if (it.isSuccessful) AppResult.Success(Unit)
            else AppResult.Failure(it.parseError())
        }
    }

    override suspend fun verifyOtp(email: String, code: String): AppResult<RemoteSession> {
        if (!networkMonitor.isOnlineNow()) return offline()
        return safe({
            authApi.verify(VerifyRequest(email = email.trim(), token = code.trim()))
        }) { it.toSession() }
    }

    override suspend fun resetPassword(
        email: String,
        code: String,
        newPassword: String,
    ): AppResult<Unit> {
        if (!networkMonitor.isOnlineNow()) return offline()
        return when (val verified = verifyOtp(email, code)) {
            is AppResult.Error -> verified
            is AppResult.Failure -> verified
            is AppResult.Success ->
                safe({
                    authApi.updatePassword(
                        bearer = "Bearer ${verified.data.accessToken}",
                        body = UpdatePasswordRequest(newPassword),
                    )
                }) { resp ->
                    if (resp.isSuccessful) AppResult.Success(Unit)
                    else AppResult.Failure(resp.parseError())
                }
        }
    }

    override suspend fun signOut(accessToken: String): AppResult<Unit> {
        if (!networkMonitor.isOnlineNow()) return AppResult.Success(Unit)
        return safe({ authApi.logout("Bearer $accessToken") }) {
            AppResult.Success(Unit) // 401/403 already means "no session"
        }
    }

    override suspend fun fetchRole(userId: String, accessToken: String): Role {
        if (!networkMonitor.isOnlineNow()) return Role.USER
        return try {
            val resp = restApi.getProfile(id = userId)
            if (resp.isSuccessful) {
                Role.fromKey(resp.body()?.firstOrNull()?.role)
            } else {
                Role.USER
            }
        } catch (e: IOException) {
            Role.USER
        }
    }
}
