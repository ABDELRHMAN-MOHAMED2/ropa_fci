package com.ropa.app.data.remote

import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity

/**
 * Catalog backend (products / brands / reviews). Two implementations:
 *  - [FakeCatalogRemoteDataSource]  - built-in seed, zero cost (default),
 *  - [SupabaseCatalogRemoteDataSource] - PostgREST, free tier.
 * The repository caches everything into Room either way.
 */
interface CatalogRemoteDataSource {

    suspend fun fetchProducts(): List<ProductEntity>

    suspend fun fetchBrands(): List<BrandEntity>

    suspend fun fetchReviews(): List<ReviewEntity>
}
