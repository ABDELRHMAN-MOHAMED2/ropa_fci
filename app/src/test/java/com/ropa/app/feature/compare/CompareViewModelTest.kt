package com.ropa.app.feature.compare

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.AppResult
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.repository.CartRepository
import com.ropa.app.data.repository.CompareRepository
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

/** Compare ViewModel: repository delegation, cap errors and cart events. */
class CompareViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeCompareRepository(
        products: List<ProductEntity>,
    ) : CompareRepository {
        val rows = MutableStateFlow(products)
        var removed: String? = null
        var cleared = false

        override fun observeCompareProducts(): Flow<List<ProductEntity>> = rows
        override fun observeIsSelected(productId: String): Flow<Boolean> =
            MutableStateFlow(rows.value.any { it.id == productId })

        override suspend fun add(product: ProductEntity): AppResult<List<ProductEntity>> =
            AppResult.Success(rows.value + product)

        override suspend fun remove(productId: String) {
            removed = productId
            rows.value = rows.value.filterNot { it.id == productId }
        }

        override suspend fun clear() {
            cleared = true
            rows.value = emptyList()
        }
    }

    private class FakeCartRepository : CartRepository {
        var added: String? = null
        override fun observeItems(): Flow<List<CartItemEntity>> = MutableStateFlow(emptyList())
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
        override suspend fun snapshot(): List<CartItemEntity> = emptyList()
    }

    private fun product(id: String) = ProductEntity(
        id = id,
        brandId = "b1",
        brandName = "Brand",
        name = "Product $id",
        priceEgp = 10.0,
    )

    @Test
    fun `empty comparison maps to the empty state`() = runTest {
        val vm = CompareViewModel(FakeCompareRepository(emptyList()), FakeCartRepository())
        advanceUntilIdle()
        assertThat(vm.state.value.isEmpty).isTrue()
    }

    @Test
    fun `remove clear and add-to-cart delegate to repositories`() = runTest {
        val compare = FakeCompareRepository(listOf(product("p1"), product("p2")))
        val cart = FakeCartRepository()
        val vm = CompareViewModel(compare, cart)
        val events = mutableListOf<CompareViewModel.Event>()
        val collector = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        assertThat(vm.state.value.isEmpty).isFalse()
        vm.remove("p1")
        vm.clear()
        vm.addToCart(product("p2"))
        advanceUntilIdle()
        collector.cancel()

        assertThat(compare.removed).isEqualTo("p1")
        assertThat(compare.cleared).isTrue()
        assertThat(cart.added).isEqualTo("p2")
        assertThat(events).contains(CompareViewModel.Event.AddedToCart)
    }
}
