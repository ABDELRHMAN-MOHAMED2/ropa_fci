package com.ropa.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.ropa.app.data.local.RopaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.ropaDataStore: DataStore<Preferences> by preferencesDataStore(name = "ropa_session")

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.ropaDataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RopaDatabase =
        Room.databaseBuilder(context, RopaDatabase::class.java, "ropa.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideProductDao(db: RopaDatabase) = db.productDao()

    @Provides
    fun provideBrandDao(db: RopaDatabase) = db.brandDao()

    @Provides
    fun provideFavoriteDao(db: RopaDatabase) = db.favoriteDao()

    @Provides
    fun provideCartDao(db: RopaDatabase) = db.cartDao()

    @Provides
    fun provideCompareDao(db: RopaDatabase) = db.compareDao()

    @Provides
    fun provideOrderDao(db: RopaDatabase) = db.orderDao()

    @Provides
    fun provideReviewDao(db: RopaDatabase) = db.reviewDao()

    @Provides
    fun provideAiUsageDao(db: RopaDatabase) = db.aiUsageDao()
}
