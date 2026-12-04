package com.ropa.app.data.repository

import com.ropa.app.data.local.FavoriteDao
import com.ropa.app.data.local.FavoriteEntity
import com.ropa.app.data.local.ProductDao
import com.ropa.app.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Favorites (feature 5). Room-only: the list is device-local and survives
 * reinstall; server sync is intentionally not required for the free tier.
 */
interface FavoritesRepository {

    fun observeFavoriteProducts(): Flow<List<ProductEntity>>

    fun observeIsFavorite(productId: String): Flow<Boolean>

    /** @return true when the product is now a favorite. */
    suspend fun toggle(product: ProductEntity): Boolean

    suspend fun clear()
}

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val productDao: ProductDao,
) : FavoritesRepository {

    override fun observeFavoriteProducts(): Flow<List<ProductEntity>> =
        combine(favoriteDao.observeAll(), productDao.observeAll()) { favorites, products ->
            val ids = favorites.map { it.productId }.toSet()
            products.filter { it.id in ids }
        }

    override fun observeIsFavorite(productId: String): Flow<Boolean> =
        favoriteDao.observeIsFavorite(productId)

    override suspend fun toggle(product: ProductEntity): Boolean {
        return if (favoriteDao.ids().contains(product.id)) {
            favoriteDao.remove(product.id)
            false
        } else {
            favoriteDao.add(FavoriteEntity(productId = product.id, addedAt = System.currentTimeMillis()))
            true
        }
    }

    override suspend fun clear() = favoriteDao.clear()
}
