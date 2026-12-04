package com.ropa.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    fun observeById(id: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE brandId = :brandId ORDER BY updatedAt DESC")
    fun observeByBrand(brandId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM products")
    suspend fun clear()
}

@Dao
interface BrandDao {
    @Query("SELECT * FROM brands ORDER BY name")
    fun observeAll(): Flow<List<BrandEntity>>

    @Query("SELECT * FROM brands WHERE id = :id")
    fun observeById(id: String): Flow<BrandEntity?>

    @Query("SELECT * FROM brands WHERE id = :id")
    suspend fun getById(id: String): BrandEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(brands: List<BrandEntity>)

    @Query("DELETE FROM brands WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM brands")
    suspend fun clear()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE productId = :productId)")
    fun observeIsFavorite(productId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE productId = :productId")
    suspend fun remove(productId: String)

    @Query("SELECT productId FROM favorites")
    suspend fun ids(): List<String>

    @Query("DELETE FROM favorites")
    suspend fun clear()
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<CartItemEntity>>

    @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM cart_items WHERE productId = :productId AND size IS :size AND color IS :color LIMIT 1")
    suspend fun find(productId: String, size: String?, color: String?): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CartItemEntity): Long

    @Query("UPDATE cart_items SET quantity = :quantity WHERE id = :id")
    suspend fun updateQuantity(id: Long, quantity: Int)

    @Query("DELETE FROM cart_items WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clear()
}

@Dao
interface CompareDao {
    @Query("SELECT * FROM compare_items ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<CompareEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM compare_items WHERE productId = :productId)")
    fun observeIsSelected(productId: String): Flow<Boolean>

    @Query("SELECT COUNT(*) FROM compare_items")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(item: CompareEntity)

    @Query("DELETE FROM compare_items WHERE productId = :productId")
    suspend fun remove(productId: String)

    @Query("DELETE FROM compare_items")
    suspend fun clear()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeById(id: String): Flow<OrderEntity?>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    fun observeItems(orderId: String): Flow<List<OrderItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<OrderItemEntity>)

    @Query("UPDATE orders SET status = :status, updatedAt = :updatedAt WHERE id = :orderId")
    suspend fun updateStatus(orderId: String, status: String, updatedAt: Long)

    @Query("UPDATE orders SET carrier = :carrier, updatedAt = :updatedAt WHERE id = :orderId")
    suspend fun updateCarrier(orderId: String, carrier: String, updatedAt: Long)

    @Query("DELETE FROM orders")
    suspend fun clear()
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeForProduct(productId: String): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reviews: List<ReviewEntity>)

    @Query("DELETE FROM reviews")
    suspend fun clear()
}

@Dao
interface AiUsageDao {
    @Query("SELECT * FROM ai_usage ORDER BY monthKey DESC")
    fun observeAll(): Flow<List<AiUsageEntity>>

    @Query("SELECT * FROM ai_usage WHERE monthKey = :monthKey")
    fun observeMonth(monthKey: String): Flow<AiUsageEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(usage: AiUsageEntity)

    @Query("DELETE FROM ai_usage")
    suspend fun clear()
}
