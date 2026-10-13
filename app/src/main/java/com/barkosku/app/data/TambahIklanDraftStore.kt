package com.barkosku.app.data

import android.content.Context

private const val PREFS_NAME = "tambah_iklan_draft"
private const val KEY_JUDUL = "judulIklan"
private const val KEY_DESKRIPSI = "deskripsiProduk"
private const val KEY_HARGA = "hargaProduk"
private const val KEY_MAX_PENAWARAN = "maxPenawaran"
private const val KEY_STOK = "stokProduk"
private const val KEY_KONDISI = "kondisiProduk"
private const val KEY_PHOTO_URIS = "photoUris"
private const val KEY_PENDING_CAMERA_URI = "pendingCameraUri"
private const val KEY_KATEGORI_ID = "kategoriId"
private const val KEY_KATEGORI_NAME = "kategoriName"
private const val KEY_SUB_KATEGORI_ID = "subKategoriId"
private const val KEY_SUB_KATEGORI_NAME = "subKategoriName"
private const val KEY_AD_ADDRESS_TEXT = "adAddressText"
private const val KEY_AD_KELURAHAN_DESA_ID = "adKelurahanDesaId"
private const val KEY_AD_LATITUDE = "adLatitude"
private const val KEY_AD_LONGITUDE = "adLongitude"
private const val PHOTO_URI_SEPARATOR = "\n"

data class TambahIklanRoutingContext(
    val kategoriId: String = "",
    val kategoriName: String = "",
    val subKategoriId: String = "",
    val subKategoriName: String = "",
    val adAddressText: String? = null,
    val adKelurahanDesaId: String? = null,
    val adLatitude: Double? = null,
    val adLongitude: Double? = null,
)

object TambahIklanDraftStore {
    fun save(context: Context, state: TambahIklanUiState, routing: TambahIklanRoutingContext) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_KATEGORI_ID, routing.kategoriId)
            .putString(KEY_KATEGORI_NAME, routing.kategoriName)
            .putString(KEY_SUB_KATEGORI_ID, routing.subKategoriId)
            .putString(KEY_SUB_KATEGORI_NAME, routing.subKategoriName)
            .putString(KEY_AD_ADDRESS_TEXT, routing.adAddressText)
            .putString(KEY_AD_KELURAHAN_DESA_ID, routing.adKelurahanDesaId)
            .putString(KEY_AD_LATITUDE, routing.adLatitude?.toString())
            .putString(KEY_AD_LONGITUDE, routing.adLongitude?.toString())
            .putString(KEY_JUDUL, state.judulIklan)
            .putString(KEY_DESKRIPSI, state.deskripsiProduk)
            .putString(KEY_HARGA, state.hargaProduk)
            .putString(KEY_MAX_PENAWARAN, state.maxPenawaran)
            .putString(KEY_STOK, state.stokProduk)
            .putString(KEY_KONDISI, state.kondisiProduk)
            .putString(KEY_PHOTO_URIS, state.photoUris.joinToString(PHOTO_URI_SEPARATOR))
            .putString(KEY_PENDING_CAMERA_URI, state.pendingCameraUri)
            .apply()
    }

    fun load(context: Context): TambahIklanUiState? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val judul = prefs.getString(KEY_JUDUL, "") ?: ""
        val deskripsi = prefs.getString(KEY_DESKRIPSI, "") ?: ""
        val harga = prefs.getString(KEY_HARGA, "") ?: ""
        val maxPenawaran = prefs.getString(KEY_MAX_PENAWARAN, "") ?: ""
        val stok = prefs.getString(KEY_STOK, "") ?: ""
        val kondisi = prefs.getString(KEY_KONDISI, "") ?: ""
        val photoUris = prefs.getString(KEY_PHOTO_URIS, "")
            ?.split(PHOTO_URI_SEPARATOR)
            ?.filter { it.isNotBlank() }
            ?: emptyList()
        val pendingCameraUri = prefs.getString(KEY_PENDING_CAMERA_URI, null)

        val isEmpty = judul.isBlank() && deskripsi.isBlank() && harga.isBlank() &&
            maxPenawaran.isBlank() && stok.isBlank() && kondisi.isBlank() && photoUris.isEmpty() &&
            pendingCameraUri.isNullOrBlank()
        if (isEmpty) return null

        return TambahIklanUiState(
            judulIklan = judul,
            deskripsiProduk = deskripsi,
            hargaProduk = harga,
            maxPenawaran = maxPenawaran,
            stokProduk = stok,
            kondisiProduk = kondisi,
            photoUris = photoUris,
            pendingCameraUri = pendingCameraUri,
        )
    }

    fun loadCameraResumeRouting(context: Context): TambahIklanRoutingContext? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_PENDING_CAMERA_URI, null).isNullOrBlank()) return null

        val kategoriId = prefs.getString(KEY_KATEGORI_ID, "") ?: ""
        val kategoriName = prefs.getString(KEY_KATEGORI_NAME, "") ?: ""
        if (kategoriId.isBlank() || kategoriName.isBlank()) return null

        return TambahIklanRoutingContext(
            kategoriId = kategoriId,
            kategoriName = kategoriName,
            subKategoriId = prefs.getString(KEY_SUB_KATEGORI_ID, "") ?: "",
            subKategoriName = prefs.getString(KEY_SUB_KATEGORI_NAME, "") ?: "",
            adAddressText = prefs.getString(KEY_AD_ADDRESS_TEXT, null),
            adKelurahanDesaId = prefs.getString(KEY_AD_KELURAHAN_DESA_ID, null),
            adLatitude = prefs.getString(KEY_AD_LATITUDE, null)?.toDoubleOrNull(),
            adLongitude = prefs.getString(KEY_AD_LONGITUDE, null)?.toDoubleOrNull(),
        )
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
