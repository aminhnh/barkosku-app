package com.barkosku.app.data

fun genderToDbValue(display: String): String? = when (display) {
    "Laki-laki" -> "laki_laki"
    "Perempuan" -> "perempuan"
    else -> null
}

fun genderToDisplay(dbValue: String?): String = when (dbValue) {
    "laki_laki" -> "Laki-laki"
    "perempuan" -> "Perempuan"
    else -> "Lainnya"
}
