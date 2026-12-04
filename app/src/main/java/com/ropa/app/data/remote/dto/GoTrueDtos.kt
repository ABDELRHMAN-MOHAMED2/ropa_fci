package com.ropa.app.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Supabase GoTrue REST DTOs (free tier Auth). */

data class TokenRequest(
    val email: String,
    val password: String,
)

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String,
)

data class SignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap(),
)

data class RecoverRequest(val email: String)

data class VerifyRequest(
    val type: String = "email",
    val email: String,
    val token: String,
)

data class UpdatePasswordRequest(val password: String)

data class SessionResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("user") val user: GoTrueUser? = null,
)

data class GoTrueUser(
    val id: String? = null,
    val email: String? = null,
    @SerializedName("user_metadata") val metadata: Map<String, String>? = null,
)

data class GoTrueError(
    val code: Int? = null,
    @SerializedName("error_code") val errorCode: String? = null,
    val msg: String? = null,
    val message: String? = null,
)
