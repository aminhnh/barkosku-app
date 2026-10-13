package com.barkosku.app.data

import com.barkosku.app.model.SellerProfile

data class TambahIklanUiState(
    val judulIklan: String = "",
    val deskripsiProduk: String = "",
    val hargaProduk: String = "",
    val maxPenawaran: String = "",
    val stokProduk: String = "",
    val kondisiProduk: String = "",
    val photoUris: List<String> = emptyList(),
    val pendingCameraUri: String? = null,
    val sellerProfile: SellerProfile? = null,
    val isPosting: Boolean = false,
    val postError: String? = null,
    val pendingItemId: String? = null,
) {
    val isMaxPenawaranTooHigh: Boolean
        get() {
            val harga = hargaProduk.toLongOrNull() ?: return false
            val maxPenawaran = maxPenawaran.toLongOrNull() ?: return false
            return maxPenawaran >= harga
        }
}

const val MAX_PENAWARAN_TOO_HIGH_MESSAGE = "Penawaran maksimum harus lebih kecil dari harga produk."
const val MAX_PENAWARAN_HELPER_TEXT = "Kosongkan jika harga pas (tidak bisa ditawar)."
