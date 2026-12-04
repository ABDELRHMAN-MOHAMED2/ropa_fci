package com.ropa.app.data.remote

import com.ropa.app.data.remote.dto.GoTrueUser
import com.ropa.app.data.remote.dto.RecoverRequest
import com.ropa.app.data.remote.dto.RefreshTokenRequest
import com.ropa.app.data.remote.dto.SessionResponse
import com.ropa.app.data.remote.dto.SignUpRequest
import com.ropa.app.data.remote.dto.TokenRequest
import com.ropa.app.data.remote.dto.UpdatePasswordRequest
import com.ropa.app.data.remote.dto.VerifyRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/** Supabase GoTrue (Auth) REST endpoints - free tier. */
interface SupabaseAuthApi {

    @POST("auth/v1/token?grant_type=password")
    suspend fun passwordGrant(@Body body: TokenRequest): Response<SessionResponse>

    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: SignUpRequest): Response<SessionResponse>

    @POST("auth/v1/recover")
    suspend fun recover(@Body body: RecoverRequest): Response<Unit>

    @POST("auth/v1/verify")
    suspend fun verify(@Body body: VerifyRequest): Response<SessionResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refresh(@Body body: RefreshTokenRequest): Response<SessionResponse>

    @POST("auth/v1/logout")
    suspend fun logout(@Header("Authorization") bearer: String): Response<Unit>

    @PATCH("auth/v1/user")
    suspend fun updatePassword(
        @Header("Authorization") bearer: String,
        @Body body: UpdatePasswordRequest,
    ): Response<Unit>

    @GET("auth/v1/user")
    suspend fun currentUser(@Header("Authorization") bearer: String): Response<GoTrueUser>
}

/** Supabase PostgREST endpoints used by the foundation (profiles/roles). */
interface SupabaseRestApi {

    @GET("rest/v1/profiles")
    suspend fun getProfile(
        @Query("id") id: String,
        @Query("select") select: String = "id,name,role",
    ): Response<List<ProfileDto>>

    // ---- catalog (RLS: approved rows are public) ----

    @GET("rest/v1/products")
    suspend fun getProducts(
        @Query("select") select: String = "*",
        @Query("status") status: String = "eq.approved",
        @Query("order") order: String = "created_at.desc",
    ): Response<List<com.ropa.app.data.remote.dto.ProductDto>>

    @GET("rest/v1/brands")
    suspend fun getBrands(
        @Query("select") select: String = "*",
        @Query("approved") approved: String = "eq.true",
        @Query("order") order: String = "name.asc",
    ): Response<List<com.ropa.app.data.remote.dto.BrandDto>>

    @GET("rest/v1/reviews")
    suspend fun getReviews(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 200,
    ): Response<List<com.ropa.app.data.remote.dto.ReviewDto>>
}

data class ProfileDto(
    val id: String? = null,
    val name: String? = null,
    val role: String? = null,
)
