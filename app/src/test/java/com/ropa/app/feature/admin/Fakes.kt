package com.ropa.app.feature.admin

import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.CartItemEntity
import com.ropa.app.data.local.OrderEntity
import com.ropa.app.data.local.OrderItemEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity
import com.ropa.app.data.repository.AuthRepository
import com.ropa.app.data.repository.CatalogRepository
import com.ropa.app.data.repository.OrderRepository
import com.ropa.app.data.session.UserSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Shared in-memory fakes for the Admin ViewModel tests (no Android/Room). */
internal class FakeAuthRepo(session: UserSession?) : AuthRepository {
    private val sessionFlow = MutableStateFlow(session)
    override val session: Flow<UserSession?> = sessionFlow
    override val demoOtp: String? = null

    override suspend fun signIn(email: String, password: String) = error("unused")
    override suspend fun signUp(name: String, email: String, password: String) = error("unused")
    override suspend fun requestPasswordReset(email: String) = error("unused")
    override suspend fun verifyOtp(email: String, code: String) = error("unused")
    override suspend fun confirmOtp(email: String, code: String) = error("unused")
    override suspend fun resetPassword(email: String, code: String, newPassword: String) = error("unused")
    override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun deleteAccount(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun warmUp() = Unit
}

internal class FakeCatalogRepo(
    brands: List<BrandEntity> = emptyList(),
    products: List<ProductEntity> = emptyList(),
) : CatalogRepository {
    val brandRows = MutableStateFlow(brands)
    val productRows = MutableStateFlow(products)

    override fun observeProducts(): Flow<List<ProductEntity>> = productRows
    override fun observeProduct(id: String): Flow<ProductEntity?> =
        MutableStateFlow(productRows.value.firstOrNull { it.id == id })

    override fun observeBrands(): Flow<List<BrandEntity>> = brandRows
    override fun observeBrand(id: String): Flow<BrandEntity?> =
        MutableStateFlow(brandRows.value.firstOrNull { it.id == id })

    override fun observeReviews(productId: String): Flow<List<ReviewEntity>> =
        MutableStateFlow(emptyList())

    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun saveProduct(product: ProductEntity) {
        productRows.value = productRows.value.filterNot { it.id == product.id } + product
    }

    override suspend fun deleteProduct(id: String) {
        productRows.value = productRows.value.filterNot { it.id == id }
    }

    override suspend fun saveBrand(brand: BrandEntity) {
        brandRows.value = brandRows.value.filterNot { it.id == brand.id } + brand
    }
    override suspend fun deleteBrand(id: String) {
        brandRows.value = brandRows.value.filterNot { it.id == id }
    }
}

internal class FakeOrderRepo(
    orders: List<OrderEntity> = emptyList(),
    items: Map<String, List<OrderItemEntity>> = emptyMap(),
) : OrderRepository {
    val orderRows = MutableStateFlow(orders)
    val itemRows = MutableStateFlow(items)

    override fun observeOrders(): Flow<List<OrderEntity>> = orderRows
    override fun observeOrder(id: String): Flow<OrderEntity?> =
        MutableStateFlow(orderRows.value.firstOrNull { it.id == id })

    override fun observeItems(orderId: String): Flow<List<OrderItemEntity>> =
        MutableStateFlow(itemRows.value[orderId].orEmpty())

    override suspend fun placeOrder(
        cartItems: List<CartItemEntity>,
        addressLine: String,
        city: String,
        phone: String,
        paymentMethod: String,
    ): OrderEntity = error("unused")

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

internal class FakeAiQuotaRepo : com.ropa.app.data.repository.AiQuotaRepository {
    private val rows = MutableStateFlow<List<com.ropa.app.data.local.AiUsageEntity>>(emptyList())
    override val maxAttemptsPerMonth: Int = 3
    override fun observeUsedThisMonth(): kotlinx.coroutines.flow.Flow<Int> =
        rows.map { list ->
            list.firstOrNull { it.monthKey == java.time.YearMonth.now().toString() }?.attempts ?: 0
        }

    override suspend fun tryConsumeAttempt(): Boolean = true
    override fun observePlatformAttempts(): kotlinx.coroutines.flow.Flow<List<com.ropa.app.data.local.AiUsageEntity>> = rows
}

internal fun testSession(brandId: String? = "brand_nour") = UserSession(
    userId = "admin-1",
    email = "admin@ropa.com",
    name = "Ahmed",
    role = com.ropa.app.data.session.Role.ADMIN,
    brandId = brandId,
)

internal fun testBrand() = BrandEntity(
    id = "brand_nour",
    name = "نُور ستوديو",
    rating = 4.8,
    productCount = 2,
    updatedAt = 1_700_000_000_000L,
)

internal fun testProduct(id: String) = ProductEntity(
    id = id,
    brandId = "brand_nour",
    brandName = "نُور ستوديو",
    name = "Product $id",
    priceEgp = 100.0,
)

internal fun testOrder(id: String, status: String, total: Double = 200.0) = OrderEntity(
    id = id,
    status = status,
    totalEgp = total,
    itemCount = 2,
    createdAt = 1_700_000_000_000L,
)

internal fun testItem(orderId: String, productId: String, qty: Int = 2) = OrderItemEntity(
    orderId = orderId,
    productId = productId,
    name = "Item $productId",
    quantity = qty,
    priceEgp = 100.0,
)

internal fun unusedMessage(): UiMessage = UiMessage.res(com.ropa.app.R.string.error_generic)
