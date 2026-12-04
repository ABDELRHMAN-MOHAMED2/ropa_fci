package com.ropa.app.data.remote

import com.ropa.app.core.util.AppResult
import com.ropa.app.data.session.Role

/** Session payload returned by any auth backend (Supabase or the fake one). */
data class RemoteSession(
    val userId: String,
    val email: String,
    val name: String,
    val accessToken: String,
    val refreshToken: String,
)

/**
 * Auth contract. Both implementations (Supabase GoTrue / built-in fake)
 * return [AppResult] with [com.ropa.app.core.util.UiMessage] errors so the
 * UI never parses server strings.
 */
interface AuthRemoteDataSource {

    suspend fun signIn(email: String, password: String): AppResult<RemoteSession>

    suspend fun signUp(name: String, email: String, password: String): AppResult<RemoteSession>

    suspend fun requestPasswordReset(email: String): AppResult<Unit>

    suspend fun verifyOtp(email: String, code: String): AppResult<RemoteSession>

    suspend fun resetPassword(email: String, code: String, newPassword: String): AppResult<Unit>

    suspend fun signOut(accessToken: String): AppResult<Unit>

    /** Role always comes from the backend - never from the client UI. */
    suspend fun fetchRole(userId: String, accessToken: String): Role

    /**
     * Brand owned by this account (ADMIN role only). Supabase can override
     * this with a profiles→brands lookup; the fake backend maps its demo
     * admin to the first seeded brand.
     */
    suspend fun fetchBrandId(userId: String, accessToken: String): String? = null

    /** Demo OTP shown in the UI when running on the built-in fake backend. */
    val demoOtp: String?
}
