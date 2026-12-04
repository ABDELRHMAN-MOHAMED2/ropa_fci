package com.ropa.app.data.repository

import com.ropa.app.core.util.AppResult
import com.ropa.app.data.session.UserSession
import kotlinx.coroutines.flow.Flow

/**
 * Auth + roles (feature 1 of the brief). The repository is the only place
 * that talks to the auth backend and the only place that writes the session.
 */
interface AuthRepository {

    /** Current session (null = signed out). Drives role-based routing. */
    val session: Flow<UserSession?>

    suspend fun signIn(email: String, password: String): AppResult<UserSession>

    suspend fun signUp(name: String, email: String, password: String): AppResult<UserSession>

    suspend fun requestPasswordReset(email: String): AppResult<Unit>

    /** OTP verification returns a session (used by the OTP screen). */
    suspend fun verifyOtp(email: String, code: String): AppResult<UserSession>

    /**
     * Verifies a code WITHOUT activating a session - used by the
     * forgot-password flow (OTP -> New password).
     */
    suspend fun confirmOtp(email: String, code: String): AppResult<Unit>

    suspend fun resetPassword(email: String, code: String, newPassword: String): AppResult<Unit>

    suspend fun signOut(): AppResult<Unit>

    /**
     * Permanently removes the local account data and signs out. Production
     * deletion must also call a backend RPC (see supabase/schema.sql); the
     * demo backend clears the local session + caches.
     */
    suspend fun deleteAccount(): AppResult<Unit>

    /** Re-hydrates the token provider from storage on app start. */
    suspend fun warmUp()

    /** Demo OTP (fake backend only) - shown as a helper while running locally. */
    val demoOtp: String?
}
