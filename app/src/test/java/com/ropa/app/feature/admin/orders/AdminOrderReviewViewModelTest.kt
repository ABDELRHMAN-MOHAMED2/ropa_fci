package com.ropa.app.feature.admin.orders

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.feature.admin.FakeOrderRepo
import com.ropa.app.feature.admin.testItem
import com.ropa.app.feature.admin.testOrder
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

/** Order review (flows 16:4777 / 16:4812): linear status transitions. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminOrderReviewViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vmFor(status: String, repo: FakeOrderRepo) = AdminOrderReviewViewModel(
        SavedStateHandle(mapOf("orderId" to "o1")),
        repo.also {
            it.orderRows.value = listOf(testOrder("o1", status))
            it.itemRows.value = mapOf("o1" to listOf(testItem("o1", "p1")))
        },
    )

    @Test
    fun `confirmed order advances to in progress`() = runTest {
        val repo = FakeOrderRepo()
        val vm = vmFor("confirmed", repo)
        val states = mutableListOf<AdminOrderReviewViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        val events = mutableListOf<AdminOrderReviewViewModel.Event>()
        val eventCollector = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        assertThat(states.last().ui is UiState.Success).isTrue()
        assertThat(states.last().nextStatus).isEqualTo("in_progress")
        assertThat(states.last().items).hasSize(1)

        vm.advanceStatus()
        advanceUntilIdle()

        assertThat(repo.orderRows.value.first().status).isEqualTo("in_progress")
        assertThat(events).hasSize(1)
        collector.cancel()
        eventCollector.cancel()
    }

    @Test
    fun `delivered order has no next step`() = runTest {
        val vm = vmFor("delivered", FakeOrderRepo())
        val states = mutableListOf<AdminOrderReviewViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        assertThat(states.last().nextStatus).isNull()
        collector.cancel()
    }
}
