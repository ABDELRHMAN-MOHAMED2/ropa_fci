package com.ropa.app.data.repository

import com.ropa.app.data.local.CartDao
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cart (features 6/7). Purely local; checkout snapshots it into an order.
 */
interface CartRepository {

    fun observeItems(): Flow<List<CartItemEntity>>

    fun observeCount(): Flow<Int>

    /** Adds a line, merging quantity when the same product/size/color exists. */
    suspend fun add(product: ProductEntity, size: String?, color: String?, quantity: Int = 1)

    suspend fun setQuantity(itemId: Long, quantity: Int)

    suspend fun remove(itemId: Long)

    suspend fun clear()

    /** Snapshot of current lines - used by checkout to build the order. */
    suspend fun snapshot(): List<CartItemEntity>
}

@Singleton
class CartRepositoryImpl @Inject constructor(
    private val cartDao: CartDao,
) : CartRepository {

    override fun observeItems(): Flow<List<CartItemEntity>> = cartDao.observeAll()

    override fun observeCount(): Flow<Int> = cartDao.observeCount()

    override suspend fun add(product: ProductEntity, size: String?, color: String?, quantity: Int) {
        val existing = cartDao.find(product.id, size, color)
        if (existing != null) {
            cartDao.upsert(existing.copy(quantity = existing.quantity + quantity))
        } else {
            cartDao.upsert(
                CartItemEntity(
                    productId = product.id,
                    name = product.name,
                    brandName = product.brandName,
                    imageUrl = product.imageUrls.firstOrNull(),
                    size = size,
                    color = color,
                    quantity = quantity,
                    priceEgp = product.priceEgp,
                    addedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun setQuantity(itemId: Long, quantity: Int) {
        if (quantity <= 0) cartDao.remove(itemId) else cartDao.updateQuantity(itemId, quantity)
    }

    override suspend fun remove(itemId: Long) = cartDao.remove(itemId)

    override suspend fun clear() = cartDao.clear()

    override suspend fun snapshot(): List<CartItemEntity> = cartDao.observeAll().first()
}
