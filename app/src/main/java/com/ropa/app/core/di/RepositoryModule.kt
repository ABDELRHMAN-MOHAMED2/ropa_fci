package com.ropa.app.core.di

import com.ropa.app.core.analytics.AnalyticsReporter
import com.ropa.app.core.analytics.AnalyticsReporterImpl
import com.ropa.app.data.repository.AiQuotaRepository
import com.ropa.app.data.repository.AiQuotaRepositoryImpl
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.AuthRepositoryImpl
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.CartRepositoryImpl
import com.ropa.app.data.repository.ConsentRepository
import com.ropa.app.data.repository.ConsentRepositoryImpl
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.CatalogRepositoryImpl
import com.ropa.app.data.repository.CompareRepository
import com.ropa.app.data.repository.CompareRepositoryImpl
import com.ropa.app.data.repository.FavoritesRepository
import com.ropa.app.data.repository.FavoritesRepositoryImpl
import com.ropa.app.data.repository.OrderRepository
import com.ropa.app.data.repository.OrderRepositoryImpl
import com.ropa.app.data.repository.PlatformAdminRepository
import com.ropa.app.data.repository.PlatformAdminRepositoryImpl
import com.ropa.app.data.repository.StyleProfileRepository
import com.ropa.app.data.repository.StyleProfileRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesRepository(impl: FavoritesRepositoryImpl): FavoritesRepository

    @Binds
    @Singleton
    abstract fun bindCartRepository(impl: CartRepositoryImpl): CartRepository

    @Binds
    @Singleton
    abstract fun bindCompareRepository(impl: CompareRepositoryImpl): CompareRepository

    @Binds
    @Singleton
    abstract fun bindOrderRepository(impl: OrderRepositoryImpl): OrderRepository

    @Binds
    @Singleton
    abstract fun bindStyleProfileRepository(impl: StyleProfileRepositoryImpl): StyleProfileRepository

    @Binds
    @Singleton
    abstract fun bindAiQuotaRepository(impl: AiQuotaRepositoryImpl): AiQuotaRepository

    @Binds
    @Singleton
    abstract fun bindPlatformAdminRepository(
        impl: PlatformAdminRepositoryImpl,
    ): PlatformAdminRepository

    @Binds
    @Singleton
    abstract fun bindConsentRepository(impl: ConsentRepositoryImpl): ConsentRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsReporter(impl: AnalyticsReporterImpl): AnalyticsReporter
}
