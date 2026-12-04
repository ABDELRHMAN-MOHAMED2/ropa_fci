package com.ropa.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ProductEntity::class,
        BrandEntity::class,
        FavoriteEntity::class,
        CartItemEntity::class,
        CompareEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        ReviewEntity::class,
        AiUsageEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class RopaDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun brandDao(): BrandDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun cartDao(): CartDao
    abstract fun compareDao(): CompareDao
    abstract fun orderDao(): OrderDao
    abstract fun reviewDao(): ReviewDao
    abstract fun aiUsageDao(): AiUsageDao
}
