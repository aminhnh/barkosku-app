package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItemPhoto(
    @SerialName("item_id") val itemId: String,
    @SerialName("photo_url") val photoUrl: String,
    @SerialName("is_cover") val isCover: Boolean = false,
    @SerialName("sort_order") val sortOrder: Int = 0,
)
