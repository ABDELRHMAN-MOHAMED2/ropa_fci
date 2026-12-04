package com.ropa.app.feature.admin.analysis

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.feature.admin.FakeAuthRepo
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.FakeOrderRepo
import com.ropa.app.feature.admin.testItem
import com.ropa.app.feature.admin.testOrder
import com.ropa.app.feature.admin.testProduct
import com.ropa.app.feature.admin.testSession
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

/** Best sellers are aggregated by product, sorted by pieces, revenue exact. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminAnalysisViewModelTest {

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
    fun `stats ignore foreign products and sort by pieces`() = runTest {
        val catalog = FakeCatalogRepo(
            products = listOf(testProduct("p1"), testProduct("p2")),
        )
        val orders = FakeOrderRepo(
            orders = listOf(testOrder("o1", "delivered"), testOrder("o2", "shipped")),
            items = mapOf(
                "o1" to listOf(
                    testItem("o1", "p1", 1),
                    testItem("o1", "foreign", 9),
                ),
                "o2" to listOf(testItem("o2", "p2", 3)),
            ),
        )
        val vm = AdminAnalysisViewModel(FakeAuthRepo(testSession()), catalog, orders)
        val states = mutableListOf<AdminAnalysisViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        val state = states.last()
        assertThat(state.ui is UiState.Success).isTrue()
        val stats = (state.ui as UiState.Success).data
        assertThat(stats.map { it.productId }).containsExactly("p2", "p1").inOrder()
        assertThat(stats.first().pieces).isEqualTo(3)
        assertThat(stats.first().revenueEgp).isEqualTo(300.0)
        assertThat(state.totalPieces).isEqualTo(4)
        collector.cancel()
    }
}
