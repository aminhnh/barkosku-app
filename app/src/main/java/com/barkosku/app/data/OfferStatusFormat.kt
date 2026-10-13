package com.barkosku.app.data

import com.barkosku.app.model.OfferStatus

fun OfferStatus.toDbValue(): String = when (this) {
    OfferStatus.PENDING -> "pending"
    OfferStatus.ACCEPTED -> "accepted"
    OfferStatus.DENIED -> "denied"
    OfferStatus.CANCELLED -> "cancelled"
}

fun OfferStatus.toDisplayLabel(): String = when (this) {
    OfferStatus.PENDING -> "Menunggu konfirmasi"
    OfferStatus.ACCEPTED -> "Diterima"
    OfferStatus.DENIED -> "Ditolak"
    OfferStatus.CANCELLED -> "Dibatalkan"
}
