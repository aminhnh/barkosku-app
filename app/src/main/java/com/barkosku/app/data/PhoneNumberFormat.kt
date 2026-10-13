package com.barkosku.app.data

const val INVALID_PHONE_MESSAGE = "Nomor handphone tidak valid. Gunakan 10-13 digit, contoh 081234567890."

private val INDONESIA_E164_REGEX = Regex("^\\+62[0-9]{9,12}$")

fun isValidIndonesiaE164(e164PhoneNumber: String?): Boolean =
    e164PhoneNumber != null && INDONESIA_E164_REGEX.matches(e164PhoneNumber)

fun toE164(localPhoneNumber: String): String? {
    val digits = localPhoneNumber.filter { it.isDigit() }
    if (digits.isEmpty()) return null
    val nationalDigits = when {
        digits.startsWith("62") -> digits.removePrefix("62")
        digits.startsWith("0") -> digits.removePrefix("0")
        else -> digits
    }
    return "+62$nationalDigits"
}

fun toLocalPhoneNumber(e164PhoneNumber: String?): String {
    if (e164PhoneNumber == null) return ""
    return "0" + e164PhoneNumber.removePrefix("+62")
}
