package com.barkosku.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val gender: String? = null,
    @SerialName("date_of_birth") val dateOfBirth: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("is_seller") val isSeller: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ProfileUpdate(
    @SerialName("full_name") val fullName: String,
    val gender: String? = null,
    @SerialName("date_of_birth") val dateOfBirth: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null
)

@Serializable
data class ProfilePhotoUpdate(
    @SerialName("photo_url") val photoUrl: String
)

@Serializable
data class ProfileSellerActivation(
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("is_seller") val isSeller: Boolean
)
