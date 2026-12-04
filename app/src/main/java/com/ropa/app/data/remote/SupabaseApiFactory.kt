package com.ropa.app.data.remote

import com.google.gson.Gson
import com.ropa.app.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the two Retrofit APIs used against Supabase. A placeholder base URL
 * keeps DI happy when the fake backend is active (no network calls happen).
 */
@Singleton
class SupabaseApiFactory @Inject constructor(
    client: okhttp3.OkHttpClient,
    gson: Gson,
) {

    private val baseUrl: String = run {
        val configured = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        if (configured.isEmpty()) "https://placeholder.supabase.co/" else "$configured/"
    }

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    val authApi: SupabaseAuthApi = retrofit.create(SupabaseAuthApi::class.java)
    val restApi: SupabaseRestApi = retrofit.create(SupabaseRestApi::class.java)
}
