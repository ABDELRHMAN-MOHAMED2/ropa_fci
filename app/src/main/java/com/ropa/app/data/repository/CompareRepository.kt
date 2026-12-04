package com.ropa.app.data.repository

import com.ropa.app.R
import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.local.CompareDao
import com.ropa.app.data.local.CompareEntity
import com.ropa.app.data.local.ProductDao
import com.ropa.app.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Compare (feature 6). Max 3 products side by side - enforced here so the
 * limit holds no matter which screen calls it.
 */
interface CompareRepository {

    val maxItems: Int get() = 3

    fun observeCompareProducts(): Flow<List<ProductEntity>>

    fun observeIsSelected(productId: String): Flow<Boolean>

    /** @return the list after adding; Error when the 3-product cap is hit. */
    suspend fun add(product: ProductEntity): AppResult<List<ProductEntity>>

    suspend fun remove(productId: String)

    suspend fun clear()
}

@Singleton
class CompareRepositoryImpl @Inject constructor(
    private val compareDao: CompareDao,
    private val productDao: ProductDao,
) : CompareRepository {

    override fun observeCompareProducts(): Flow<List<ProductEntity>> =
        combine(compareDao.observeAll(), productDao.observeAll()) { selected, products ->
            resolve(selected, products)
        }

    override fun observeIsSelected(productId: String): Flow<Boolean> =
        compareDao.observeIsSelected(productId)

    override suspend fun add(product: ProductEntity): AppResult<List<ProductEntity>> {
        val selected = compareDao.observeAll().first()
        if (selected.any { it.productId == product.id }) {
            return AppResult.Success(resolve(selected, productDao.observeAll().first()))
        }
        if (selected.size >= maxItems) {
            return AppResult.Error(UiMessage.res(R.string.compare_full))
        }
        compareDao.add(CompareEntity(productId = product.id, addedAt = System.currentTimeMillis()))
        val after = compareDao.observeAll().first()
        return AppResult.Success(resolve(after, productDao.observeAll().first()))
    }

    override suspend fun remove(productId: String) = compareDao.remove(productId)

    override suspend fun clear() = compareDao.clear()

    private fun resolve(selected: List<CompareEntity>, products: List<ProductEntity>): List<ProductEntity> {
        val byId = products.associateBy { it.id }
        return selected.sortedBy { it.addedAt }.mapNotNull { byId[it.productId] }
    }
}
