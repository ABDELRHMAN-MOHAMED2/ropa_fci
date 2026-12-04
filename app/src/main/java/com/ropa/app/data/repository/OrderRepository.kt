package com.ropa.app.data.repository

import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.local.OrderDao
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orders (features 7/10). Checkout snapshots the cart into an immutable
 * order + items and clears the cart in one place (business logic lives here,
 * never in the UI).
 */
interface OrderRepository {

    fun observeOrders(): Flow<List<OrderEntity>>

    fun observeOrder(id: String): Flow<OrderEntity?>

    fun observeItems(orderId: String): Flow<List<OrderItemEntity>>

    /** Builds the order from a cart snapshot, stores it, empties the cart. */
    suspend fun placeOrder(
        cartItems: List<CartItemEntity>,
        addressLine: String,
        city: String,
        phone: String,
        paymentMethod: String, // card | cash
    ): OrderEntity

    /** Admin (Phase 3): move an order to its next fulfilment status. */
    suspend fun updateStatus(orderId: String, status: String)

    /** Super Admin (Phase 4): override the shipping carrier. */
    suspend fun updateCarrier(orderId: String, carrier: String)

    companion object {
        /** Linear fulfilment path used by the Admin order-review screen. */
        val STATUS_FLOW = listOf(
            "pending", "confirmed", "in_progress", "shipped", "delivered",
        )
    }
}

@Singleton
class OrderRepositoryImpl @Inject constructor(
    private val orderDao: OrderDao,
    private val cartRepository: CartRepository,
) : OrderRepository {

    override fun observeOrders(): Flow<List<OrderEntity>> = orderDao.observeAll()

    override fun observeOrder(id: String): Flow<OrderEntity?> = orderDao.observeById(id)

    override fun observeItems(orderId: String): Flow<List<OrderItemEntity>> =
        orderDao.observeItems(orderId)

    override suspend fun placeOrder(
        cartItems: List<CartItemEntity>,
        addressLine: String,
        city: String,
        phone: String,
        paymentMethod: String,
    ): OrderEntity {
        val orderId = UUID.randomUUID().toString().take(8).uppercase()
        val now = System.currentTimeMillis()
        val subtotal = cartItems.sumOf { it.priceEgp * it.quantity }
        // Same rule as the cart/checkout screens (core/util/Pricing).
        val total = com.ropa.app.core.util.Pricing.total(subtotal)
        val count = cartItems.sumOf { it.quantity }

        val order = OrderEntity(
            id = orderId,
            status = "pending",
            totalEgp = total,
            itemCount = count,
            createdAt = now,
            addressLine = addressLine,
            paymentMethod = paymentMethod,
        )
        orderDao.upsertOrder(order)
        orderDao.upsertItems(
            cartItems.mapIndexed { index, item ->
                OrderItemEntity(
                    id = index.toLong(),
                    orderId = orderId,
                    productId = item.productId,
                    name = item.name,
                    imageUrl = item.imageUrl,
                    size = item.size,
                    color = item.color,
                    quantity = item.quantity,
                    priceEgp = item.priceEgp,
                )
            },
        )
        cartRepository.clear()
        return order
    }

    override suspend fun updateStatus(orderId: String, status: String) =
        orderDao.updateStatus(orderId, status, System.currentTimeMillis())

    override suspend fun updateCarrier(orderId: String, carrier: String) =
        orderDao.updateCarrier(orderId, carrier, System.currentTimeMillis())
}
