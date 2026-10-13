package com.barkosku.app.data

import com.barkosku.app.model.Region

data class SignupUiState(
    val fullName: String = "",
    val gender: String? = null,
    val dateOfBirthMillis: Long? = null,
    val email: String = "",
    val password: String = "",
    val phoneNumber: String = "",
    val shopName: String = "",
    val addressText: String = "",
    val provinsi: Region? = null,
    val kabupatenKota: Region? = null,
    val kecamatan: Region? = null,
    val kelurahanDesa: Region? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val phoneError: String? = null,
)
