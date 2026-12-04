package com.ropa.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Product reviews (feature: product detail, flows 4:3351). */
@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val userName: String,
    val rating: Int, // 1..5
    val body: String? = null,
    val createdAt: Long = 0L,
)
