package com.ropa.app.data.remote

import com.ropa.app.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the current Supabase access token for the OkHttp interceptor.
 * Kept out of logs and never persisted outside DataStore (SessionManager).
 */
@Singleton
class AuthTokenProvider @Inject constructor() {

    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY
    val baseUrl: String = BuildConfig.SUPABASE_URL

    @Volatile
    var accessToken: String? = null

    fun clear() {
        accessToken = null
    }
}
