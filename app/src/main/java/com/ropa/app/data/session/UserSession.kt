package com.ropa.app.data.session

/**
 * Authenticated session snapshot. Tokens are stored in DataStore (private
 * app storage) - never in plain SharedPreferences and never logged.
 */
data class UserSession(
    val userId: String,
    val email: String,
    val name: String,
    val role: Role,
    val accessToken: String = "",
    val refreshToken: String = "",
    /** Brand owned by an ADMIN account; null for users and super admins. */
    val brandId: String? = null,
)
