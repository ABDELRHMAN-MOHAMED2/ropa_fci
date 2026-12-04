package com.ropa.app.core.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.ropa.app.BuildConfig
import com.ropa.app.data.remote.AuthRemoteDataSource
import com.ropa.app.data.remote.BackendSelector
import com.ropa.app.data.remote.CatalogRemoteDataSource
import com.ropa.app.data.remote.FakeCatalogRemoteDataSource
import com.ropa.app.data.remote.SupabaseApiFactory
import com.ropa.app.data.remote.SupabaseAuthApi
import com.ropa.app.data.remote.SupabaseAuthRemoteDataSource
import com.ropa.app.data.remote.SupabaseCatalogRemoteDataSource
import com.ropa.app.data.remote.SupabaseInterceptor
import com.ropa.app.data.remote.SupabaseRestApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().setLenient().create()

    @Provides
    @Singleton
    fun provideOkHttpClient(interceptor: SupabaseInterceptor): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(interceptor)
        if (BuildConfig.DEBUG) {
            builder.addInterceptor(
                HttpLoggingInterceptor().apply {
                    // BASIC: headers are useful, bodies may contain tokens.
                    level = HttpLoggingInterceptor.Level.BASIC
                },
            )
        }
        return builder.build()
    }

    @Provides
    @Singleton
    fun provideApiFactory(client: OkHttpClient, gson: Gson): SupabaseApiFactory =
        SupabaseApiFactory(client, gson)

    @Provides
    fun provideAuthApi(factory: SupabaseApiFactory): SupabaseAuthApi = factory.authApi

    @Provides
    fun provideRestApi(factory: SupabaseApiFactory): SupabaseRestApi = factory.restApi

    /** Fake backend by default; Supabase when configured (see README.md). */
    @Provides
    @Singleton
    fun provideAuthRemoteDataSource(impl: BackendSelector): AuthRemoteDataSource = impl

    /** Catalogue: built-in seed by default, Supabase PostgREST when configured. */
    @Provides
    @Singleton
    fun provideCatalogRemoteDataSource(
        fake: FakeCatalogRemoteDataSource,
        real: SupabaseCatalogRemoteDataSource,
    ): CatalogRemoteDataSource =
        if (BuildConfig.USE_FAKE_BACKEND || BuildConfig.SUPABASE_URL.isBlank()) fake else real
}
