package com.ropa.app.data.repository

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.AppResult
import com.ropa.app.data.local.CompareDao
import com.ropa.app.data.local.CompareEntity
import com.ropa.app.data.local.ProductDao
import com.ropa.app.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Compare (feature 6): the 3-product cap is enforced in the repository. */
class CompareRepositoryTest {

    private class FakeCompareDao : CompareDao {
        val rows = MutableStateFlow<List<CompareEntity>>(emptyList())

        override fun observeAll(): Flow<List<CompareEntity>> = rows
        override fun observeIsSelected(productId: String): Flow<Boolean> =
            MutableStateFlow(rows.value.any { it.productId == productId })

        override fun observeCount(): Flow<Int> = MutableStateFlow(rows.value.size)

        override suspend fun add(item: CompareEntity) {
            if (rows.value.none { it.productId == item.productId }) {
                rows.value = rows.value + item
            }
        }

        override suspend fun remove(productId: String) {
            rows.value = rows.value.filterNot { it.productId == productId }
        }

        override suspend fun clear() {
            rows.value = emptyList()
        }
    }

    private class FakeProductDao(products: List<ProductEntity>) : ProductDao {
        val rows = MutableStateFlow(products)
        override fun observeAll(): Flow<List<ProductEntity>> = rows
        override fun observeById(id: String): Flow<ProductEntity?> =
            MutableStateFlow(rows.value.firstOrNull { it.id == id })

        override fun observeByBrand(brandId: String): Flow<List<ProductEntity>> =
            MutableStateFlow(rows.value.filter { it.brandId == brandId })

        override suspend fun getById(id: String): ProductEntity? = rows.value.firstOrNull { it.id == id }
        override suspend fun upsertAll(products: List<ProductEntity>) {
            rows.value = products
        }

        override suspend fun clear() {
            rows.value = emptyList()
        }

        override suspend fun deleteById(id: String) {
            rows.value = rows.value.filterNot { it.id == id }
        }
    }

    private fun product(id: String) = ProductEntity(
        id = id,
        brandId = "b1",
        brandName = "Brand",
        name = "Product $id",
        priceEgp = 100.0,
    )

    @Test
    fun `fourth product is rejected with the localized cap message`() = runTest {
        val compareDao = FakeCompareDao()
        val products = (1..4).map { product("p$it") }
        val repo = CompareRepositoryImpl(compareDao, FakeProductDao(products))

        products.take(3).forEach {
            assertThat(repo.add(it) is AppResult.Success).isTrue()
        }
        val fourth = repo.add(products[3])
        assertThat(fourth is AppResult.Error).isTrue()
        assertThat(compareDao.rows.value).hasSize(3)
    }

    @Test
    fun `adding the same product twice does not duplicate it`() = runTest {
        val compareDao = FakeCompareDao()
        val p = product("p1")
        val repo = CompareRepositoryImpl(compareDao, FakeProductDao(listOf(p)))

        assertThat(repo.add(p) is AppResult.Success).isTrue()
        assertThat(repo.add(p) is AppResult.Success).isTrue()
        assertThat(compareDao.rows.value).hasSize(1)
    }

    @Test
    fun `removing a product frees a slot`() = runTest {
        val compareDao = FakeCompareDao()
        val products = (1..4).map { product("p$it") }
        val repo = CompareRepositoryImpl(compareDao, FakeProductDao(products))

        products.take(3).forEach { repo.add(it) }
        repo.remove("p1")
        assertThat(repo.add(products[3]) is AppResult.Success).isTrue()
        assertThat(compareDao.rows.value.map { it.productId }).containsExactly("p2", "p3", "p4")
    }
}
