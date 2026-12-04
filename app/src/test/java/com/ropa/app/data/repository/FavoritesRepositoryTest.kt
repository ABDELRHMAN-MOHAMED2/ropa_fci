package com.ropa.app.data.repository

import com.google.common.truth.Truth.assertThat
import com.ropa.app.data.local.FavoriteDao
import com.ropa.app.data.local.FavoriteEntity
import com.ropa.app.data.local.ProductDao
import com.ropa.app.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Favorites (feature 5): toggle + filtered observation, device-local. */
class FavoritesRepositoryTest {

    private class FakeFavoriteDao : FavoriteDao {
        val rows = MutableStateFlow<List<FavoriteEntity>>(emptyList())

        override fun observeAll(): Flow<List<FavoriteEntity>> = rows
        override fun observeIsFavorite(productId: String): Flow<Boolean> =
            MutableStateFlow(rows.value.any { it.productId == productId })

        override suspend fun add(favorite: FavoriteEntity) {
            if (rows.value.none { it.productId == favorite.productId }) {
                rows.value = rows.value + favorite
            }
        }

        override suspend fun remove(productId: String) {
            rows.value = rows.value.filterNot { it.productId == productId }
        }

        override suspend fun ids(): List<String> = rows.value.map { it.productId }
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
    fun `toggle adds then removes a favorite`() = runTest {
        val favorites = FakeFavoriteDao()
        val products = FakeProductDao(listOf(product("p1"), product("p2")))
        val repo = FavoritesRepositoryImpl(favorites, products)

        assertThat(repo.toggle(products.rows.value[0])).isTrue()
        assertThat(favorites.ids()).containsExactly("p1")
        assertThat(repo.observeIsFavorite("p1").first()).isTrue()

        assertThat(repo.toggle(products.rows.value[0])).isFalse()
        assertThat(favorites.ids()).isEmpty()
        assertThat(repo.observeIsFavorite("p1").first()).isFalse()
    }

    @Test
    fun `only favorited products are observed`() = runTest {
        val favorites = FakeFavoriteDao()
        val catalog = listOf(product("p1"), product("p2"), product("p3"))
        val products = FakeProductDao(catalog)
        val repo = FavoritesRepositoryImpl(favorites, products)

        repo.toggle(catalog[2])
        repo.toggle(catalog[0])

        assertThat(repo.observeFavoriteProducts().first().map { it.id })
            .containsExactly("p3", "p1")
    }
}
