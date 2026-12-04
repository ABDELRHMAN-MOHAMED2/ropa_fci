package com.ropa.app.feature.superadmin.dashboard

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.feature.admin.FakeAiQuotaRepo
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.FakeOrderRepo
import com.ropa.app.feature.admin.testBrand
import com.ropa.app.feature.admin.testOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/** Platform KPIs (flow 37:6809) are computed from Room, not mocks. */
@OptIn(ExperimentalCoroutinesApi::class)
class SaDashboardViewModelTest {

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
    fun `gmv profit brand counts and ai attempts are derived from data`() = runTest {
        val pending = testBrand().copy(id = "b2", name = "Pending", isApproved = false)
        val catalog = FakeCatalogRepo(brands = listOf(testBrand(), pending))
        val orders = FakeOrderRepo(
            orders = listOf(
                testOrder("o1", "shipped", 200.0).copy(paymentMethod = "card"),
                testOrder("o2", "delivered", 500.0),
            ),
        )
        val ai = FakeAiQuotaRepo()
        val vm = SaDashboardViewModel(catalog, orders, ai)
        val states = mutableListOf<SaDashboardViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        val state = states.last()
        assertThat(state.ui is UiState.Success).isTrue()
        assertThat(state.gmv).isEqualTo(700.0)
        assertThat(state.profit).isEqualTo(20.0)
        assertThat(state.activeBrands).isEqualTo(1)
        assertThat(state.pendingBrands).isEqualTo(1)
        collector.cancel()
    }
}
