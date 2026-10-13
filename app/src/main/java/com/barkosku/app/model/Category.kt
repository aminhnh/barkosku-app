package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Category(
    val id: String,
    @SerialName("parent_id") val parentId: String? = null,
    val name: String,
    @SerialName("icon_key") val iconKey: String? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
)
