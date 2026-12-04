package com.ropa.app.feature.favorites

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.FavoritesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Favorites ViewModel: list state, heart toggles and add-to-cart events. */
class FavoritesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeFavoritesRepository(
        products: List<ProductEntity>,
    ) : FavoritesRepository {
        val rows = MutableStateFlow(products)
        var toggled: String? = null

        override fun observeFavoriteProducts(): Flow<List<ProductEntity>> = rows
        override fun observeIsFavorite(productId: String): Flow<Boolean> =
            MutableStateFlow(rows.value.any { it.id == productId })

        override suspend fun toggle(product: ProductEntity): Boolean {
            toggled = product.id
            return true
        }

        override suspend fun clear() {
            rows.value = emptyList()
        }
    }

    private class FakeCartRepository : CartRepository {
        var added: String? = null
        override fun observeItems(): Flow<List<com.ropa.app.data.local.CartItemEntity>> =
            MutableStateFlow(emptyList())

        override fun observeCount(): Flow<Int> = MutableStateFlow(0)
        override suspend fun add(
            product: ProductEntity,
            size: String?,
            color: String?,
            quantity: Int,
        ) {
            added = product.id
        }

        override suspend fun setQuantity(itemId: Long, quantity: Int) = Unit
        override suspend fun remove(itemId: Long) = Unit
        override suspend fun clear() = Unit
        override suspend fun snapshot(): List<com.ropa.app.data.local.CartItemEntity> = emptyList()
    }

    private fun product(id: String) = ProductEntity(
        id = id,
        brandId = "b1",
        brandName = "Brand",
        name = "Product $id",
        priceEgp = 10.0,
    )

    @Test
    fun `favorites list and ids are exposed as success state`() = runTest {
        val favorites = FakeFavoritesRepository(listOf(product("p1"), product("p2")))
        val vm = FavoritesViewModel(favorites, FakeCartRepository())
        advanceUntilIdle()

        assertThat(vm.state.value.ui is UiState.Success).isTrue()
        assertThat((vm.state.value.ui as UiState.Success).data.map { it.id })
            .containsExactly("p1", "p2").inOrder()
        assertThat(vm.state.value.favoriteIds).containsExactly("p1", "p2")
        assertThat(vm.state.value.isEmpty).isFalse()
    }

    @Test
    fun `heart toggle and add-to-cart delegate to repositories`() = runTest {
        val favorites = FakeFavoritesRepository(listOf(product("p1")))
        val cart = FakeCartRepository()
        val vm = FavoritesViewModel(favorites, cart)
        val events = mutableListOf<FavoritesViewModel.Event>()
        val collector = launch {
            vm.events.collect { events.add(it) }
        }

        vm.onFavoriteClick(product("p1"))
        vm.addToCart(product("p1"))
        advanceUntilIdle()
        collector.cancel()

        assertThat(favorites.toggled).isEqualTo("p1")
        assertThat(cart.added).isEqualTo("p1")
        assertThat(events).contains(FavoritesViewModel.Event.AddedToCart)
    }
}
