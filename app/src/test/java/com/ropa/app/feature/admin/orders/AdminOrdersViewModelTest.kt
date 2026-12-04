package com.ropa.app.feature.admin.orders

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.ropa.app.feature.admin.FakeAuthRepo
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.FakeOrderRepo
import com.ropa.app.feature.admin.testItem
import com.ropa.app.feature.admin.testOrder
import com.ropa.app.feature.admin.testProduct
import com.ropa.app.feature.admin.testSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Admin orders: only the brand's orders are visible and filters are real. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminOrdersViewModelTest {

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
    fun `pending filter keeps only pending and confirmed orders`() = runTest {
        val catalog = FakeCatalogRepo(products = listOf(testProduct("p1")))
        val orders = FakeOrderRepo(
            orders = listOf(
                testOrder("o1", "pending"),
                testOrder("o2", "confirmed"),
                testOrder("o3", "shipped"),
            ),
            items = mapOf(
                "o1" to listOf(testItem("o1", "p1")),
                "o2" to listOf(testItem("o2", "p1")),
                "o3" to listOf(testItem("o3", "p1")),
            ),
        )
        val vm = AdminOrdersViewModel(
            SavedStateHandle(mapOf("statusFilter" to "pending")),
            FakeAuthRepo(testSession()),
            catalog,
            orders,
        )
        val states = mutableListOf<AdminOrdersViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        val state = states.last()
        assertThat(state.ui is com.ropa.app.core.util.UiState.Success).isTrue()
        assertThat((state.ui as com.ropa.app.core.util.UiState.Success).data.map { it.id })
            .containsExactly("o1", "o2")
        collector.cancel()
    }

    @Test
    fun `review event carries the order id`() = runTest {
        val vm = AdminOrdersViewModel(
            SavedStateHandle(),
            FakeAuthRepo(testSession()),
            FakeCatalogRepo(products = listOf(testProduct("p1"))),
            FakeOrderRepo(),
        )
        val events = mutableListOf<AdminOrdersViewModel.Event>()
        val collector = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        vm.onReview("o7")
        advanceUntilIdle()

        assertThat(events).contains(AdminOrdersViewModel.Event.OpenReview("o7"))
        assertThat(AdminOrdersViewModel.matchesFilter("confirmed", "pending")).isTrue()
        assertThat(AdminOrdersViewModel.matchesFilter("delivered", "shipped")).isTrue()
        collector.cancel()
    }
}
