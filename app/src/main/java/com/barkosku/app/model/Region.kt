package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Region(
    val id: String,
    val name: String,
    @SerialName("parent_id") val parentId: String? = null,
    val level: String? = null
)
