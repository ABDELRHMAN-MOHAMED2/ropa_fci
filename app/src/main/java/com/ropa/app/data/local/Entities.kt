package com.ropa.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Offline cache tables. Supabase remains the source of truth; these tables
 * keep Home/Favorites/Cart/Compare/Orders working offline and make the
 * ViewModels unit-testable (requirement: Room cache).
 */

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val brandId: String,
    val brandName: String,
    val name: String,
    val nameEn: String? = null,
    val description: String? = null,
    val priceEgp: Double,
    val oldPriceEgp: Double? = null,
    val imageUrls: List<String> = emptyList(),
    val category: String = "",
    val gender: String = "unisex",
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val stock: Int = 0,
    val rating: Double = 0.0,
    val reviewCount: Int = 0,
    /** Style tags used by the personalised "For you" feed (feature 2). */
    val styleTags: List<String> = emptyList(),
    val isApproved: Boolean = true,
    val updatedAt: Long = 0L,
)

@Entity(tableName = "brands")
data class BrandEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameEn: String? = null,
    val bio: String? = null,
    val logoUrl: String? = null,
    val coverUrl: String? = null,
    val city: String? = null,
    // Contact options on the brand profile (feature 4).
    val phone: String? = null,
    val whatsapp: String? = null,
    val email: String? = null,
    val instagram: String? = null,
    val website: String? = null,
    // Seller policy pages (feature 9) - plain rich text rendered in-app.
    val policyShipping: String? = null,
    val policyReturns: String? = null,
    val policyPrivacy: String? = null,
    val rating: Double = 0.0,
    val productCount: Int = 0,
    val updatedAt: Long = 0L,
    // Platform governance (Phase 4): approval / suspension / visibility.
    val isApproved: Boolean = true,
    val isSuspended: Boolean = false,
    val featured: Boolean = false,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val productId: String,
    val addedAt: Long = 0L,
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: String,
    val name: String,
    val brandName: String,
    val imageUrl: String? = null,
    val size: String? = null,
    val color: String? = null,
    val quantity: Int = 1,
    val priceEgp: Double,
    val addedAt: Long = 0L,
)

@Entity(tableName = "compare_items")
data class CompareEntity(
    @PrimaryKey val productId: String,
    val addedAt: Long = 0L,
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val status: String, // pending | confirmed | in_progress | shipped | delivered | canceled
    val totalEgp: Double,
    val itemCount: Int,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val addressLine: String? = null,
    val paymentMethod: String? = null, // card | cash
    val carrier: String? = null,
    val timelineJson: String? = null,
)

@Entity(tableName = "order_items")
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderId: String,
    val productId: String,
    val name: String,
    val imageUrl: String? = null,
    val size: String? = null,
    val color: String? = null,
    val quantity: Int,
    val priceEgp: Double,
)

/**
 * Offline mirror of the "3 AI attempts / month" quota from the design
 * (Style Survey screen 115:411 + Try-On limit screen 185:2039).
 * The backend is authoritative; this makes the limit visible offline.
 */
@Entity(tableName = "ai_usage")
data class AiUsageEntity(
    @PrimaryKey val monthKey: String, // e.g. "2026-11"
    val attempts: Int = 0,
    val updatedAt: Long = 0L,
)
