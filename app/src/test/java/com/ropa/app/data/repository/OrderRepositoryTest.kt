package com.ropa.app.data.repository

import com.google.common.truth.Truth.assertThat
import com.ropa.app.core.util.Pricing
import com.ropa.app.data.local.CartDao
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.local.OrderDao
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Orders (features 7/10): checkout snapshots the cart in one place. */
class OrderRepositoryTest {

    private class FakeOrderDao : OrderDao {
        val orders = MutableStateFlow<List<OrderEntity>>(emptyList())
        val items = MutableStateFlow<List<OrderItemEntity>>(emptyList())

        override fun observeAll(): Flow<List<OrderEntity>> = orders
        override fun observeById(id: String): Flow<OrderEntity?> =
            MutableStateFlow(orders.value.firstOrNull { it.id == id })

        override fun observeItems(orderId: String): Flow<List<OrderItemEntity>> =
            MutableStateFlow(items.value.filter { it.orderId == orderId })

        override suspend fun upsertOrder(order: OrderEntity) {
            orders.value = orders.value.filterNot { it.id == order.id } + order
        }

        override suspend fun upsertItems(newItems: List<OrderItemEntity>) {
            items.value = items.value + newItems
        }

        override suspend fun clear() {
            orders.value = emptyList()
            items.value = emptyList()
        }

        override suspend fun updateStatus(orderId: String, status: String, updatedAt: Long) {
            orders.value = orders.value.map {
                if (it.id == orderId) it.copy(status = status, updatedAt = updatedAt) else it
            }
        }

        override suspend fun updateCarrier(orderId: String, carrier: String, updatedAt: Long) {
            orders.value = orders.value.map {
                if (it.id == orderId) it.copy(carrier = carrier, updatedAt = updatedAt) else it
            }
        }
    }

    private class FakeCartRepository : CartRepository {
        val rows = MutableStateFlow<List<CartItemEntity>>(emptyList())
        var clears = 0

        override fun observeItems(): Flow<List<CartItemEntity>> = rows
        override fun observeCount(): Flow<Int> = MutableStateFlow(rows.value.sumOf { it.quantity })

        override suspend fun add(product: ProductEntity, size: String?, color: String?, quantity: Int) {
            rows.value = rows.value + CartItemEntity(
                productId = product.id,
                name = product.name,
                brandName = product.brandName,
                quantity = quantity,
                priceEgp = product.priceEgp,
                size = size,
                color = color,
            )
        }

        override suspend fun setQuantity(itemId: Long, quantity: Int) = Unit
        override suspend fun remove(itemId: Long) = Unit

        override suspend fun clear() {
            clears++
            rows.value = emptyList()
        }

        override suspend fun snapshot(): List<CartItemEntity> = rows.first()
    }

    private fun line(id: Long, price: Double, qty: Int) = CartItemEntity(
        id = id,
        productId = "p$id",
        name = "Product $id",
        brandName = "Brand",
        quantity = qty,
        priceEgp = price,
    )

    @Test
    fun `order total uses the shared shipping rule`() = runTest {
        val dao = FakeOrderDao()
        val cart = FakeCartRepository()
        cart.rows.value = listOf(line(1, 800.0, 2)) // EGP 1,600 → free shipping
        val repo = OrderRepositoryImpl(dao, cart)

        val order = repo.placeOrder(
            cartItems = cart.snapshot(),
            addressLine = "Sheikh Zayed, Giza",
            city = "Giza",
            phone = "01000000000",
            paymentMethod = "cash",
        )

        assertThat(order.status).isEqualTo("pending")
        assertThat(order.itemCount).isEqualTo(2)
        assertThat(order.totalEgp).isEqualTo(1_600.0)
        assertThat(order.addressLine).isEqualTo("Sheikh Zayed, Giza")
        assertThat(dao.items.value).hasSize(1)
        assertThat(cart.clears).isEqualTo(1)
        assertThat(cart.rows.value).isEmpty()
    }

    @Test
    fun `small carts include the flat 50 EGP shipping fee`() = runTest {
        val dao = FakeOrderDao()
        val cart = FakeCartRepository()
        val items = listOf(line(1, 49.0, 1), line(2, 50.0, 1))
        cart.rows.value = items
        val repo = OrderRepositoryImpl(dao, cart)

        val order = repo.placeOrder(items, "Cairo", "Cairo", "01111111111", "card")

        assertThat(Pricing.shipping(99.0)).isEqualTo(50.0)
        assertThat(order.totalEgp).isEqualTo(149.0)
        assertThat(order.paymentMethod).isEqualTo("card")
        assertThat(dao.items.value).hasSize(2)
        assertThat(dao.items.value.map { it.orderId }.toSet()).containsExactly(order.id)
    }
}
