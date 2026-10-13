package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Item(
    val id: String,
    @SerialName("seller_id") val sellerId: String,
    @SerialName("category_id") val categoryId: String,
    @SerialName("kelurahan_desa_id") val kelurahanDesaId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val title: String,
    val description: String? = null,
    val price: Long,
    @SerialName("max_offer") val maxOffer: Long? = null,
    @SerialName("is_negotiable") val isNegotiable: Boolean = false,
    val stock: Int,
    val condition: ItemCondition,
)
