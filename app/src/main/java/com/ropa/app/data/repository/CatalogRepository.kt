package com.ropa.app.data.repository

import com.ropa.app.core.util.AppResult
import com.ropa.app.core.util.UiMessage
import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity
import com.ropa.app.data.remote.CatalogRemoteDataSource
import com.ropa.app.data.local.BrandDao
import com.ropa.app.data.local.ProductDao
import com.ropa.app.data.local.ReviewDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Catalog (products / brands / reviews). Room is the single source of truth;
 * [refresh] pulls the remote catalogue into it (fake seed or Supabase).
 */
interface CatalogRepository {

    fun observeProducts(): Flow<List<ProductEntity>>

    fun observeProduct(id: String): Flow<ProductEntity?>

    fun observeBrands(): Flow<List<BrandEntity>>

    fun observeBrand(id: String): Flow<BrandEntity?>

    fun observeReviews(productId: String): Flow<List<ReviewEntity>>

    /** Re-syncs the catalogue from the backend into Room. */
    suspend fun refresh(): AppResult<Unit>

    /** Admin (Phase 3): publish/update a product of the owned brand. */
    suspend fun saveProduct(product: ProductEntity)

    /** Admin / Super Admin (Phase 3-4): withdraw a product or approval request. */
    suspend fun deleteProduct(id: String)

    /** Admin (Phase 3): publish the brand's seller policies and profile. */
    suspend fun saveBrand(brand: BrandEntity)

    /** Super Admin (Phase 4): remove a brand from the marketplace. */
    suspend fun deleteBrand(id: String)
}

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val remote: CatalogRemoteDataSource,
    private val productDao: ProductDao,
    private val brandDao: BrandDao,
    private val reviewDao: ReviewDao,
) : CatalogRepository {

    override fun observeProducts(): Flow<List<ProductEntity>> = productDao.observeAll()

    override fun observeProduct(id: String): Flow<ProductEntity?> = productDao.observeById(id)

    override fun observeBrands(): Flow<List<BrandEntity>> = brandDao.observeAll()

    override fun observeBrand(id: String): Flow<BrandEntity?> = brandDao.observeById(id)

    override fun observeReviews(productId: String): Flow<List<ReviewEntity>> =
        reviewDao.observeForProduct(productId)

    override suspend fun refresh(): AppResult<Unit> = try {
        val products = remote.fetchProducts()
        val brands = remote.fetchBrands()
        val reviews = remote.fetchReviews()
        if (products.isEmpty() && brands.isEmpty()) {
            // Backend unreachable or empty - keep whatever Room already has.
            AppResult.Error(UiMessage.res(com.ropa.app.R.string.error_server))
        } else {
            productDao.upsertAll(products)
            brandDao.upsertAll(brands)
            reviewDao.upsertAll(reviews)
            AppResult.Success(Unit)
        }
    } catch (e: Exception) {
        AppResult.Error(UiMessage.res(com.ropa.app.R.string.error_network), e)
    }

    override suspend fun saveProduct(product: ProductEntity) =
        productDao.upsertAll(listOf(product))

    override suspend fun deleteProduct(id: String) = productDao.deleteById(id)

    override suspend fun saveBrand(brand: BrandEntity) =
        brandDao.upsertAll(listOf(brand))

    override suspend fun deleteBrand(id: String) = brandDao.deleteById(id)
}
