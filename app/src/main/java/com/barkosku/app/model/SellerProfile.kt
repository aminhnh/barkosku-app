package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SellerProfile(
    val id: String,
    @SerialName("shop_name") val shopName: String,
    @SerialName("address_text") val addressText: String? = null,
    @SerialName("kelurahan_desa_id") val kelurahanDesaId: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null
)

@Serializable
data class SellerProfileLocationUpdate(
    @SerialName("address_text") val addressText: String,
    @SerialName("kelurahan_desa_id") val kelurahanDesaId: String? = null,
    val latitude: Double,
    val longitude: Double
)
