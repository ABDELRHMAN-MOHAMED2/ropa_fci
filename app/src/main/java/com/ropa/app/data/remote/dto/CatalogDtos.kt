package com.ropa.app.data.remote.dto

import com.ropa.app.data.local.BrandEntity
import com.ropa.app.data.local.ProductEntity
import com.ropa.app.data.local.ReviewEntity

/** PostgREST row for public.products (Supabase free tier). */
data class ProductDto(
    val id: String? = null,
    val brand_id: String? = null,
    val name: String? = null,
    val name_en: String? = null,
    val description: String? = null,
    val price_egp: Double? = null,
    val old_price_egp: Double? = null,
    val image_urls: List<String>? = null,
    val category: String? = null,
    val gender: String? = null,
    val sizes: List<String>? = null,
    val colors: List<String>? = null,
    val stock: Int? = null,
    val rating: Double? = null,
    val review_count: Int? = null,
    val styles: List<String>? = null,
    val status: String? = null,
    val created_at: String? = null,
)

fun ProductDto.toEntity(now: Long = System.currentTimeMillis()): ProductEntity? {
    val id = id ?: return null
    val brandId = brand_id ?: return null
    val price = price_egp ?: return null
    return ProductEntity(
        id = id,
        brandId = brandId,
        brandName = name_en ?: name ?: "",
        name = name ?: "",
        nameEn = name_en,
        description = description,
        priceEgp = price,
        oldPriceEgp = old_price_egp,
        imageUrls = image_urls ?: emptyList(),
        category = category ?: "other",
        gender = gender ?: "unisex",
        sizes = sizes ?: emptyList(),
        colors = colors ?: emptyList(),
        stock = stock ?: 0,
        rating = rating ?: 0.0,
        reviewCount = review_count ?: 0,
        styleTags = styles ?: emptyList(),
        isApproved = status == "approved",
        updatedAt = now,
    )
}

/** PostgREST row for public.brands. */
data class BrandDto(
    val id: String? = null,
    val owner_id: String? = null,
    val slug: String? = null,
    val name: String? = null,
    val name_en: String? = null,
    val bio: String? = null,
    val logo_url: String? = null,
    val cover_url: String? = null,
    val city: String? = null,
    val phone: String? = null,
    val whatsapp: String? = null,
    val email: String? = null,
    val instagram: String? = null,
    val website: String? = null,
    val policy_shipping: String? = null,
    val policy_returns: String? = null,
    val policy_privacy: String? = null,
    val rating: Double? = null,
    val approved: Boolean? = null,
)

fun BrandDto.toEntity(productCount: Int = 0, now: Long = System.currentTimeMillis()): BrandEntity? {
    val id = id ?: return null
    val name = name ?: return null
    return BrandEntity(
        id = id,
        name = name,
        nameEn = name_en,
        bio = bio,
        logoUrl = logo_url,
        coverUrl = cover_url,
        city = city,
        phone = phone,
        whatsapp = whatsapp,
        email = email,
        instagram = instagram,
        website = website,
        policyShipping = policy_shipping,
        policyReturns = policy_returns,
        policyPrivacy = policy_privacy,
        rating = rating ?: 0.0,
        productCount = productCount,
        updatedAt = now,
    )
}

/** PostgREST row for public.reviews. */
data class ReviewDto(
    val id: String? = null,
    val product_id: String? = null,
    val user_id: String? = null,
    val rating: Int? = null,
    val body: String? = null,
    val created_at: String? = null,
)

fun ReviewDto.toEntity(userName: String = "", now: Long = System.currentTimeMillis()): ReviewEntity? {
    val id = id ?: return null
    val productId = product_id ?: return null
    return ReviewEntity(
        id = id,
        productId = productId,
        userName = userName,
        rating = rating ?: 5,
        body = body,
        createdAt = now,
    )
}
