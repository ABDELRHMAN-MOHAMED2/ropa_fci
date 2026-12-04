package com.ropa.app.feature.superadmin.brands

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.testBrand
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

/** Requests (flow 33:5409): approve/cancel pending brands and products. */
@OptIn(ExperimentalCoroutinesApi::class)
class SaRequestsViewModelTest {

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
    fun `pending items are listed and approvals are persisted`() = runTest {
        val repo = FakeCatalogRepo(
            brands = listOf(testBrand().copy(id = "b2", isApproved = false)),
            products = listOf(testProduct("p1").copy(isApproved = false)),
        )
        val vm = SaRequestsViewModel(repo)
        val states = mutableListOf<SaRequestsViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        val items = (states.last().ui as UiState.Success).data
        assertThat(states.last().isEmpty).isFalse()
        assertThat(items.map { it.kind }).containsExactly("brand", "product")

        vm.decide(items.first { it.kind == "brand" }, true)
        vm.decide(items.first { it.kind == "product" }, false)
        advanceUntilIdle()

        assertThat(repo.brandRows.value.first { it.id == "b2" }.isApproved).isTrue()
        assertThat(repo.productRows.value.any { it.id == "p1" }).isFalse()
        collector.cancel()
    }
}
