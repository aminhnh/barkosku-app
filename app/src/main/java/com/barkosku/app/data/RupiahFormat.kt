package com.barkosku.app.data

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

fun formatRupiah(amount: Long): String {
    if (amount <= 0L) return "Rp0"
    return "Rp" + amount.toString().reversed().chunked(3).joinToString(".").reversed()
}

fun groupDigitsWithDots(digits: String): String =
    if (digits.isEmpty()) "" else digits.reversed().chunked(3).joinToString(".").reversed()

val RupiahThousandsVisualTransformation = VisualTransformation { text ->
    val digits = text.text.filter { it.isDigit() }
    val n = digits.length
    val grouped = groupDigitsWithDots(digits)
    val totalDots = if (n == 0) 0 else (n - 1) / 3

    val offsetMapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int): Int {
            val p = offset.coerceIn(0, n)
            val dotsAfter = (n - p) / 3
            val dotsBefore = totalDots - dotsAfter
            return (p + dotsBefore).coerceIn(0, grouped.length)
        }

        override fun transformedToOriginal(offset: Int): Int {
            val t = offset.coerceIn(0, grouped.length)
            val dotsBeforeT = grouped.substring(0, t).count { it == '.' }
            return (t - dotsBeforeT).coerceIn(0, n)
        }
    }

    TransformedText(AnnotatedString(grouped), offsetMapping)
}
