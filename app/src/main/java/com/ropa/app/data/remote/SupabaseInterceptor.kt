package com.ropa.app.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Adds the Supabase `apikey` + optional `Authorization` headers to every
 * call made against the Supabase host (PostgREST + GoTrue).
 */
@Singleton
class SupabaseInterceptor @Inject constructor(
    private val tokenProvider: AuthTokenProvider,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .addHeader("apikey", tokenProvider.anonKey)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
        tokenProvider.accessToken?.let { token ->
            if (token.isNotBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
        }
        return chain.proceed(builder.build())
    }
}
