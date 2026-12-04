package com.ropa.app.feature.admin.dashboard

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.feature.admin.FakeAuthRepo
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.FakeOrderRepo
import com.ropa.app.feature.admin.testBrand
import com.ropa.app.feature.admin.testItem
import com.ropa.app.feature.admin.testOrder
import com.ropa.app.feature.admin.testProduct
import com.ropa.app.feature.admin.testSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Dashboard KPIs must come from the owned brand's catalog and orders only. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminDashboardViewModelTest {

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
    fun `kpis use only orders containing the brand products`() = runTest {
        val catalog = FakeCatalogRepo(
            brands = listOf(testBrand()),
            products = listOf(testProduct("p1"), testProduct("p2")),
        )
        val orders = FakeOrderRepo(
            orders = listOf(
                testOrder("o1", "pending", 200.0),
                testOrder("o2", "shipped", 300.0),
                testOrder("o3", "pending", 500.0), // another brand's order
            ),
            items = mapOf(
                "o1" to listOf(testItem("o1", "p1")),
                "o2" to listOf(testItem("o2", "p2")),
                "o3" to listOf(testItem("o3", "foreign")),
            ),
        )
        val vm = AdminDashboardViewModel(FakeAuthRepo(testSession()), catalog, orders)
        val states = mutableListOf<AdminDashboardViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        val state = states.last()
        assertThat(state.ui is UiState.Success).isTrue()
        assertThat(state.salesEgp).isEqualTo(500.0)
        assertThat(state.pendingOrders).isEqualTo(1)
        assertThat(state.productCount).isEqualTo(2)
        assertThat(state.rating).isEqualTo(4.8)
        collector.cancel()
    }

    @Test
    fun `missing brand surfaces an error state`() = runTest {
        val catalog = FakeCatalogRepo(brands = emptyList(), products = emptyList())
        val vm = AdminDashboardViewModel(FakeAuthRepo(testSession()), catalog, FakeOrderRepo())
        val states = mutableListOf<AdminDashboardViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        assertThat(states.last().ui is UiState.Error).isTrue()
        collector.cancel()
    }
}
