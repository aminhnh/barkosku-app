package com.barkosku.app.model

import androidx.annotation.DrawableRes
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class UsedItem(
    val name: String,
    @DrawableRes val imageRes: Int,
    val city: String,
    val condition: ItemCondition,
    val price: String,
    val id: String? = null,
    val photoUrl: String? = null,
    val sellerId: String? = null,
    val categoryId: String? = null,
    val createdAt: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val priceValue: Long = 0,
    val stock: Int = 1,
    val isSold: Boolean = false,
    val viewCount: Int = 0,
    val favoriteCount: Int = 0,
    val shareCount: Int = 0,
)

@Serializable
enum class ItemCondition {
    @SerialName("baru") BARU,
    @SerialName("seperti_baru") SEPERTI_BARU,
    @SerialName("jarang_dipakai") JARANG_DIPAKAI,
    @SerialName("sering_dipakai") SERING_DIPAKAI,
}
