package com.barkosku.app.ui.view_model

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.barkosku.app.data.MAX_PENAWARAN_TOO_HIGH_MESSAGE
import com.barkosku.app.data.TambahIklanUiState
import com.barkosku.app.data.supabase
import com.barkosku.app.model.Item
import com.barkosku.app.model.ItemCondition
import com.barkosku.app.model.ItemPhoto
import com.barkosku.app.model.SellerProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.SessionRequiredException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val KEY_JUDUL = "judulIklan"
private const val KEY_DESKRIPSI = "deskripsiProduk"
private const val KEY_HARGA = "hargaProduk"
private const val KEY_MAX_PENAWARAN = "maxPenawaran"
private const val KEY_STOK = "stokProduk"
private const val KEY_KONDISI = "kondisiProduk"
private const val KEY_PHOTO_URIS = "photoUris"
private const val KEY_PENDING_CAMERA_URI = "pendingCameraUri"
private const val KEY_PENDING_ITEM_ID = "pendingItemId"

class TambahIklanViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TambahIklanUiState(
            judulIklan = savedStateHandle[KEY_JUDUL] ?: "",
            deskripsiProduk = savedStateHandle[KEY_DESKRIPSI] ?: "",
            hargaProduk = savedStateHandle[KEY_HARGA] ?: "",
            maxPenawaran = savedStateHandle[KEY_MAX_PENAWARAN] ?: "",
            stokProduk = savedStateHandle[KEY_STOK] ?: "",
            kondisiProduk = savedStateHandle[KEY_KONDISI] ?: "",
            photoUris = savedStateHandle.get<ArrayList<String>>(KEY_PHOTO_URIS) ?: emptyList(),
            pendingCameraUri = savedStateHandle[KEY_PENDING_CAMERA_URI],
            pendingItemId = savedStateHandle[KEY_PENDING_ITEM_ID],
        )
    )
    val uiState: StateFlow<TambahIklanUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val userId = supabase.auth.currentUserOrNull()?.id ?: return@launch
            val profile = supabase.from("seller_profiles").select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<SellerProfile>()
            _uiState.value = _uiState.value.copy(sellerProfile = profile)
        }
    }

    fun onJudulChange(value: String) {
        if (value.length > 50) return
        savedStateHandle[KEY_JUDUL] = value
        _uiState.value = _uiState.value.copy(judulIklan = value)
    }

    fun onDeskripsiChange(value: String) {
        if (value.length > 2000) return
        savedStateHandle[KEY_DESKRIPSI] = value
        _uiState.value = _uiState.value.copy(deskripsiProduk = value)
    }

    fun onHargaChange(value: String) {
        savedStateHandle[KEY_HARGA] = value
        _uiState.value = _uiState.value.copy(hargaProduk = value)
    }

    fun onMaxPenawaranChange(value: String) {
        savedStateHandle[KEY_MAX_PENAWARAN] = value
        _uiState.value = _uiState.value.copy(maxPenawaran = value)
    }

    fun onStokChange(value: String) {
        savedStateHandle[KEY_STOK] = value
        _uiState.value = _uiState.value.copy(stokProduk = value)
    }

    fun onKondisiSelect(value: String) {
        savedStateHandle[KEY_KONDISI] = value
        _uiState.value = _uiState.value.copy(kondisiProduk = value)
    }

    fun addPhotoUri(uri: String) {
        val updated = ArrayList(_uiState.value.photoUris).apply { add(uri) }
        savedStateHandle[KEY_PHOTO_URIS] = updated
        _uiState.value = _uiState.value.copy(photoUris = updated)
    }

    fun setCoverPhoto(index: Int) {
        val updated = ArrayList(_uiState.value.photoUris).apply { add(0, removeAt(index)) }
        savedStateHandle[KEY_PHOTO_URIS] = updated
        _uiState.value = _uiState.value.copy(photoUris = updated)
    }

    fun removePhotoAt(index: Int) {
        val updated = ArrayList(_uiState.value.photoUris).apply { removeAt(index) }
        savedStateHandle[KEY_PHOTO_URIS] = updated
        _uiState.value = _uiState.value.copy(photoUris = updated)
    }

    fun setPendingCameraUri(uri: String?) {
        savedStateHandle[KEY_PENDING_CAMERA_URI] = uri
        _uiState.value = _uiState.value.copy(pendingCameraUri = uri)
    }

    fun setPostError(message: String) {
        _uiState.value = _uiState.value.copy(postError = message)
    }

    fun postIklan(
        contentResolver: ContentResolver,
        sellerId: String,
        kelurahanDesaId: String?,
        latitude: Double?,
        longitude: Double?,
        categoryId: String,
        condition: ItemCondition,
        onSuccess: (String) -> Unit,
    ) {
        val state = _uiState.value
        val price = state.hargaProduk.toLongOrNull()
        val stock = state.stokProduk.toIntOrNull()
        if (price == null || stock == null) {
            _uiState.value = state.copy(postError = "Harga dan stok harus berupa angka yang valid.")
            return
        }
        val maxOffer = state.maxPenawaran.toLongOrNull()
        if (state.isMaxPenawaranTooHigh) {
            _uiState.value = state.copy(postError = MAX_PENAWARAN_TOO_HIGH_MESSAGE)
            return
        }

        val itemId = state.pendingItemId ?: UUID.randomUUID().toString()
        savedStateHandle[KEY_PENDING_ITEM_ID] = itemId
        _uiState.value = state.copy(isPosting = true, postError = null, pendingItemId = itemId)
        viewModelScope.launch {
            try {
                supabase.from("items").upsert(
                    Item(
                        id = itemId,
                        sellerId = sellerId,
                        categoryId = categoryId,
                        kelurahanDesaId = kelurahanDesaId,
                        latitude = latitude,
                        longitude = longitude,
                        title = state.judulIklan,
                        description = state.deskripsiProduk.ifBlank { null },
                        price = price,
                        maxOffer = maxOffer,
                        isNegotiable = maxOffer != null,
                        stock = stock,
                        condition = condition,
                    )
                )

                supabase.from("item_photos").delete {
                    filter { eq("item_id", itemId) }
                }

                state.photoUris.forEachIndexed { index, uriString ->
                    val bytes = contentResolver.openInputStream(Uri.parse(uriString))
                        ?.use { it.readBytes() }
                        ?: return@forEachIndexed
                    val path = "$sellerId/$itemId/$index.jpg"
                    supabase.storage.from("item-photos").upload(path, bytes) {
                        contentType = ContentType.Image.JPEG
                        upsert = true
                    }
                    val photoUrl = supabase.storage.from("item-photos").publicUrl(path)
                    supabase.from("item_photos").insert(
                        ItemPhoto(itemId = itemId, photoUrl = photoUrl, isCover = index == 0, sortOrder = index)
                    )
                }

                savedStateHandle[KEY_JUDUL] = ""
                savedStateHandle[KEY_DESKRIPSI] = ""
                savedStateHandle[KEY_HARGA] = ""
                savedStateHandle[KEY_MAX_PENAWARAN] = ""
                savedStateHandle[KEY_STOK] = ""
                savedStateHandle[KEY_KONDISI] = ""
                savedStateHandle[KEY_PHOTO_URIS] = ArrayList<String>()
                savedStateHandle[KEY_PENDING_ITEM_ID] = null
                _uiState.value = _uiState.value.copy(
                    judulIklan = "",
                    deskripsiProduk = "",
                    hargaProduk = "",
                    maxPenawaran = "",
                    stokProduk = "",
                    kondisiProduk = "",
                    photoUris = emptyList(),
                    isPosting = false,
                    pendingItemId = null,
                )
                onSuccess(itemId)
            } catch (e: Exception) {
                Log.e("TambahIklan", "postIklan failed for itemId=$itemId", e)
                _uiState.value = _uiState.value.copy(isPosting = false, postError = e.toPostIklanErrorMessage())
            }
        }
    }

    private fun Exception.toPostIklanErrorMessage(): String = when {
        this is PostgrestRestException && code == "23503" ->
            "Kamu perlu menjadi penjual untuk memposting iklan."

        this is PostgrestRestException && code == "23514" -> MAX_PENAWARAN_TOO_HIGH_MESSAGE

        this is SessionRequiredException -> "Sesi tidak ditemukan. Silakan masuk kembali."

        else -> "Gagal memposting iklan"
    }
}
