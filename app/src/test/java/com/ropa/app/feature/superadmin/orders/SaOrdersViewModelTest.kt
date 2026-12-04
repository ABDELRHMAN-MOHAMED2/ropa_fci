package com.ropa.app.feature.superadmin.orders

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.FakeOrderRepo
import com.ropa.app.feature.admin.testBrand
import com.ropa.app.feature.admin.testItem
import com.ropa.app.feature.admin.testOrder
import com.ropa.app.feature.admin.testProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Global order list (flows 34:5621 / 34:5838): filters and brand names. */
@OptIn(ExperimentalCoroutinesApi::class)
class SaOrdersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `active filter keeps live orders and resolves brand names`() = runTest {
        val catalog = FakeCatalogRepo(
            brands = listOf(testBrand()),
            products = listOf(testProduct("p1")),
        )
        val orders = FakeOrderRepo(
            orders = listOf(
                testOrder("o1", "shipped"),
                testOrder("o2", "canceled"),
            ),
            items = mapOf(
                "o1" to listOf(testItem("o1", "p1")),
                "o2" to listOf(testItem("o2", "p1")),
            ),
        )
        val vm = SaOrdersViewModel(catalog, orders)
        val states = mutableListOf<SaOrdersViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()
        assertThat((states.last().ui as UiState.Success).data).hasSize(2)
        assertThat(states.last().ui.let { (it as UiState.Success).data.first().brands })
            .isEqualTo("نُور ستوديو")

        vm.onFilter("active")
        advanceUntilIdle()
        assertThat((states.last().ui as UiState.Success).data.map { it.order.id })
            .containsExactly("o1")
        collector.cancel()
    }
}
