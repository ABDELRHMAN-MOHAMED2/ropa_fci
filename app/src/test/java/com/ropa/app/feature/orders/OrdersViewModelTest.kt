package com.ropa.app.feature.orders

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.UiState
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.repository.OrderRepository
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

/** Orders ViewModel: grouped line items, empty state and tracking event. */
class OrdersViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeOrderRepository(
        orders: List<OrderEntity>,
        items: List<OrderItemEntity>,
    ) : OrderRepository {
        val orderRows = MutableStateFlow(orders)
        val itemRows = MutableStateFlow(items)

        override fun observeOrders(): Flow<List<OrderEntity>> = orderRows
        override fun observeOrder(id: String): Flow<OrderEntity?> =
            MutableStateFlow(orderRows.value.firstOrNull { it.id == id })

        override fun observeItems(orderId: String): Flow<List<OrderItemEntity>> =
            MutableStateFlow(itemRows.value.filter { it.orderId == orderId })

        override suspend fun placeOrder(
            cartItems: List<CartItemEntity>,
            addressLine: String,
            city: String,
            phone: String,
            paymentMethod: String,
        ): OrderEntity = error("not used in this test")

        override suspend fun updateStatus(orderId: String, status: String) {
            orderRows.value = orderRows.value.map {
                if (it.id == orderId) it.copy(status = status) else it
            }
        }

        override suspend fun updateCarrier(orderId: String, carrier: String) {
            orderRows.value = orderRows.value.map {
                if (it.id == orderId) it.copy(carrier = carrier) else it
            }
        }
    }

    private fun order(id: String) = OrderEntity(
        id = id,
        status = "shipped",
        totalEgp = 99.0,
        itemCount = 1,
        createdAt = 1_700_000_000_000L,
    )

    @Test
    fun `orders expose success state with items grouped by id`() = runTest {
        val repo = FakeOrderRepository(
            listOf(order("o1")),
            listOf(OrderItemEntity(orderId = "o1", productId = "p1", name = "Dress", quantity = 1, priceEgp = 99.0)),
        )
        val vm = OrdersViewModel(repo)
        val states = mutableListOf<OrdersViewModel.State>()
        val collector = launch { vm.state.collect { states.add(it) } }
        advanceUntilIdle()

        val latest = states.last()
        assertThat(latest.ui is UiState.Success).isTrue()
        assertThat(latest.isEmpty).isFalse()
        assertThat(latest.itemsByOrder["o1"]).hasSize(1)
        collector.cancel()
    }

    @Test
    fun `empty orders and tracking events`() = runTest {
        val repo = FakeOrderRepository(emptyList(), emptyList())
        val vm = OrdersViewModel(repo)
        val states = mutableListOf<OrdersViewModel.State>()
        val stateCollector = launch { vm.state.collect { states.add(it) } }
        val events = mutableListOf<OrdersViewModel.Event>()
        val collector = launch { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        assertThat(states.last().isEmpty).isTrue()
        vm.onTrack("o1")
        advanceUntilIdle()
        collector.cancel()

        assertThat(events).contains(OrdersViewModel.Event.OpenTracking("o1"))
        assertThat(OrderTrackingViewModel.stepFor("shipped")).isEqualTo(3)
        assertThat(OrderTrackingViewModel.stepFor("delivered")).isEqualTo(4)
        collector.cancel()
        stateCollector.cancel()
    }
}
