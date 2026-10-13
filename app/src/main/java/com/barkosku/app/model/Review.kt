package com.barkosku.app.model

data class Review(
    val id: String,
    val offerId: String,
    val itemId: String,
    val buyerId: String,
    val sellerId: String,
    val rating: Int,
    val comment: String?,
    val sellerResponse: String?,
    val createdAt: String?,
    val respondedAt: String?,
    val itemTitle: String = "",
    val itemPhotoUrl: String? = null,
)
