package com.ropa.app.data.remote

import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity
import com.ropa.app.data.remote.dto.BrandDto
import com.ropa.app.data.remote.dto.ProductDto
import com.ropa.app.data.remote.dto.ReviewDto
import com.ropa.app.data.remote.dto.toEntity
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

/** Supabase PostgREST catalog - free tier, RLS enforced server-side. */
@Singleton
class SupabaseCatalogRemoteDataSource @Inject constructor(
    private val rest: SupabaseRestApi,
) : CatalogRemoteDataSource {

    override suspend fun fetchProducts(): List<ProductEntity> {
        val response: Response<List<ProductDto>> = rest.getProducts()
        if (!response.isSuccessful) return emptyList()
        val now = System.currentTimeMillis()
        return response.body().orEmpty().mapNotNull { it.toEntity(now) }
    }

    override suspend fun fetchBrands(): List<BrandEntity> {
        val response = rest.getBrands()
        if (!response.isSuccessful) return emptyList()
        val now = System.currentTimeMillis()
        return response.body().orEmpty().mapNotNull { it.toEntity(now = now) }
    }

    override suspend fun fetchReviews(): List<ReviewEntity> {
        val response = rest.getReviews()
        if (!response.isSuccessful) return emptyList()
        val now = System.currentTimeMillis()
        return response.body().orEmpty().mapNotNull { it.toEntity(now = now) }
    }
}
