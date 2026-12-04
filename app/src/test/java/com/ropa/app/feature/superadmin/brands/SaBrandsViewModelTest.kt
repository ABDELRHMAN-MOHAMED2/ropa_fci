package com.ropa.app.feature.superadmin.brands

import com.google.common.truth.Truth.assertThat
import com.ropa.app.feature.admin.FakeCatalogRepo
import com.ropa.app.feature.admin.testBrand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Brand governance (flow 47:1131) writes through CatalogRepository. */
@OptIn(ExperimentalCoroutinesApi::class)
class SaBrandsViewModelTest {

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
    fun `approve suspend feature and remove mutate the brand`() = runTest {
        val repo = FakeCatalogRepo(brands = listOf(testBrand()))
        val vm = SaBrandsViewModel(repo)
        advanceUntilIdle()

        val brand = repo.brandRows.value.first()
        vm.onAction(brand, SaBrandsViewModel.Action.SUSPEND)
        advanceUntilIdle()
        assertThat(repo.brandRows.value.first().isSuspended).isTrue()

        vm.onAction(repo.brandRows.value.first(), SaBrandsViewModel.Action.FEATURE)
        advanceUntilIdle()
        assertThat(repo.brandRows.value.first().featured).isTrue()

        val pending = testBrand().copy(id = "b2", isApproved = false)
        repo.saveBrand(pending)
        vm.onAction(pending, SaBrandsViewModel.Action.APPROVE)
        advanceUntilIdle()
        assertThat(repo.brandRows.value.first { it.id == "b2" }.isApproved).isTrue()

        vm.onAction(repo.brandRows.value.first { it.id == "b2" }, SaBrandsViewModel.Action.REMOVE)
        advanceUntilIdle()
        assertThat(repo.brandRows.value.any { it.id == "b2" }).isFalse()
    }
}
