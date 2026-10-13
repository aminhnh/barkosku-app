package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class OfferStatus {
    @SerialName("pending") PENDING,
    @SerialName("accepted") ACCEPTED,
    @SerialName("denied") DENIED,
    @SerialName("cancelled") CANCELLED,
}

data class Offer(
    val id: String,
    val conversationId: String,
    val itemId: String,
    val buyerId: String,
    val sellerId: String,
    val amount: Long,
    val status: OfferStatus,
    val createdAt: String?,
    val resolvedAt: String?,
    val itemTitle: String = "",
    val itemPhotoUrl: String? = null,
    val itemLocation: String? = null,
)
