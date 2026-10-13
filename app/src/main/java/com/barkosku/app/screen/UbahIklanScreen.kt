package com.barkosku.app.screen

import android.content.res.Configuration
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.barkosku.app.data.MAX_PENAWARAN_HELPER_TEXT
import com.barkosku.app.data.MAX_PENAWARAN_TOO_HIGH_MESSAGE
import com.barkosku.app.data.ITEM_PHOTO_MAX_SIDE
import com.barkosku.app.data.decodeScaledBitmap
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toJpegBytes
import com.barkosku.app.model.ItemPhoto
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private sealed class EditIklanPhoto {
    data class Existing(val url: String) : EditIklanPhoto()
    data class New(val bitmap: ImageBitmap) : EditIklanPhoto()
}

@Composable
fun UbahIklanScreen(
    itemId: String,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()
    var showFotoSheet by remember { mutableStateOf(false) }
    var showKonfirmasiDialog by remember { mutableStateOf(false) }
    val photos = remember { mutableStateListOf<EditIklanPhoto>() }

    var judulIklan by remember { mutableStateOf("") }
    var deskripsiProduk by remember { mutableStateOf("") }
    var hargaProduk by remember { mutableStateOf("") }
    var maxPenawaran by remember { mutableStateOf("") }

    var sellerId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(itemId) {
        isLoading = true
        loadError = null
        sellerId = supabase.auth.currentUserOrNull()?.id
        val data = ItemRepository.getItemForEdit(itemId)
        if (data == null) {
            loadError = "Iklan tidak ditemukan."
        } else {
            judulIklan = data.title
            deskripsiProduk = data.description.orEmpty()
            hargaProduk = data.price.toString()
            maxPenawaran = data.maxOffer?.toString() ?: ""
            photos.clear()
            photos.addAll(data.photoUrls.map { EditIklanPhoto.Existing(it) })
        }
        isLoading = false
    }

    val hargaSetelahPenawaran = ((hargaProduk.toLongOrNull() ?: 0L) - (maxPenawaran.toLongOrNull() ?: 0L)).coerceAtLeast(0L)

    val isMaxPenawaranTooHigh = run {
        val harga = hargaProduk.toLongOrNull() ?: return@run false
        val max = maxPenawaran.toLongOrNull() ?: return@run false
        max >= harga
    }

    val isFormValid = !isLoading &&
        judulIklan.isNotBlank() &&
        deskripsiProduk.isNotBlank() &&
        hargaProduk.isNotBlank() &&
        !isMaxPenawaranTooHigh &&
        photos.isNotEmpty() &&
        !isSaving

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        bitmap?.let { photos.add(EditIklanPhoto.New(it.asImageBitmap())) }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            decodeScaledBitmap(context, it, ITEM_PHOTO_MAX_SIDE)
                ?.let { bmp -> photos.add(EditIklanPhoto.New(bmp.asImageBitmap())) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
    }

    fun dismissSheet() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { showFotoSheet = false }
    }

    if (showFotoSheet) {
        FotoSourceBottomSheet(
            sheetState = sheetState,
            onDismiss = ::dismissSheet,
            onAmbilGambar = {
                dismissSheet()
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    cameraLauncher.launch(null)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onPilihDariGaleri = {
                dismissSheet()
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }

    if (showKonfirmasiDialog) {
        KonfirmasiUbahIklanDialog(
            onDismiss = { showKonfirmasiDialog = false },
            onSimpan = {
                showKonfirmasiDialog = false
                val currentSellerId = sellerId
                if (currentSellerId == null) {
                    saveError = "Sesi tidak ditemukan. Silakan masuk kembali."
                } else {
                    scope.launch {
                        saveError = null
                        isSaving = true
                        try {
                            updateIklan(
                                itemId = itemId,
                                sellerId = currentSellerId,
                                judul = judulIklan,
                                deskripsi = deskripsiProduk,
                                harga = hargaProduk.toLongOrNull() ?: 0L,
                                maxOffer = maxPenawaran.toLongOrNull(),
                                photos = photos
                            )
                            onSaved()
                        } catch (e: Exception) {
                            saveError = e.toUbahIklanErrorMessage()
                        } finally {
                            isSaving = false
                        }
                    }
                }
            },
            onPeriksaKembali = { showKonfirmasiDialog = false }
        )
    }

    Scaffold(
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = BarkoskuScreen.UbahIklan.title,
                authTopAppBarType = AuthTopAppBarType.PageTitle,
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column {
                    if (saveError != null) {
                        Text(
                            text = saveError!!,
                            color = RedTertiary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                        )
                    }
                    Button(
                        onClick = { showKonfirmasiDialog = true },
                        enabled = isFormValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BluePrimary,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE9EDFB),
                            disabledContentColor = Color(0xFFAEB4C9)
                        ),
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (isSaving) "Menyimpan..." else "Simpan Perubahan",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (loadError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = loadError!!, textAlign = TextAlign.Center)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(Modifier.height(20.dp))

                EditFotoSection(
                    photos = photos,
                    onAddFotoClick = { showFotoSheet = true },
                    onRemoveFoto = { index -> photos.removeAt(index) }
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(
                    label = "Judul Iklan",
                    required = true,
                    counter = "${judulIklan.length}/50"
                )
                AdFormSubtitle("Sebutkan merek ataupun keterangan produk")
                OutlinedTextField(
                    value = judulIklan,
                    onValueChange = { if (it.length <= 50) judulIklan = it },
                    singleLine = true,
                    shape = shapes.medium,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(
                    label = "Deskripsi Produk",
                    required = true,
                    counter = "${deskripsiProduk.length}/2000"
                )
                AdFormSubtitle("Deskripsikan produkmu sebaik mungkin untuk menarik pembeli")
                OutlinedTextField(
                    value = deskripsiProduk,
                    onValueChange = { if (it.length <= 2000) deskripsiProduk = it },
                    minLines = 5,
                    shape = shapes.medium,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Harga Produk", required = true)
                AdCurrencyInputField(
                    value = hargaProduk,
                    onValueChange = { hargaProduk = it }
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Maksimal Jumlah Penawaran")
                AdCurrencyInputField(
                    value = maxPenawaran,
                    onValueChange = { maxPenawaran = it },
                    errorMessage = if (isMaxPenawaranTooHigh) MAX_PENAWARAN_TOO_HIGH_MESSAGE else null,
                    helperText = MAX_PENAWARAN_HELPER_TEXT
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Harga Produk Setelah Penawaran")
                AdCurrencyInputField(
                    value = if (hargaSetelahPenawaran == 0L) "" else hargaSetelahPenawaran.toString(),
                    onValueChange = {},
                    enabled = false
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EditFotoSection(
    photos: List<EditIklanPhoto>,
    onAddFotoClick: () -> Unit,
    onRemoveFoto: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = buildAnnotatedString {
                    append("Foto Produk")
                    withStyle(SpanStyle(color = RedTertiary, fontWeight = FontWeight.SemiBold)) {
                        append(" *")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "${photos.size}/8",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    AdFormSubtitle("Pilih foto produkmu.")

    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        photos.forEachIndexed { index, photo ->
            Box(modifier = Modifier.size(80.dp)) {
                when (photo) {
                    is EditIklanPhoto.Existing -> AsyncImage(
                        model = photo.url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(shapes.medium)
                    )
                    is EditIklanPhoto.New -> Image(
                        bitmap = photo.bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(shapes.medium)
                    )
                }
                if (index == 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Color.Black.copy(alpha = 0.45f),
                                RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                            )
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Sampul", color = Color.White, fontSize = 10.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(18.dp)
                        .background(Color.White, CircleShape)
                        .clickable { onRemoveFoto(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = Color.DarkGray
                    )
                }
            }
        }

        if (photos.size < 8) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(shapes.medium)
                    .clickable(onClick = onAddFotoClick),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = Color(0xFF0A5ECC),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        ),
                        cornerRadius = CornerRadius(8.dp.toPx())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = BluePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text("Foto", fontSize = 11.sp, color = BluePrimary)
                }
            }
        }
    }
}

@Composable
private fun KonfirmasiUbahIklanDialog(
    onDismiss: () -> Unit,
    onSimpan: () -> Unit,
    onPeriksaKembali: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = null)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Simpan Perubahan Iklan?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Pastikan data yang kamu ubah sudah sesuai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = onSimpan,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Simpan", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(2.dp))

                    OutlinedButton(
                        onClick = onPeriksaKembali,
                        border = BorderStroke(1.dp, BluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Periksa Kembali", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Serializable
private data class ItemEditFields(
    val title: String,
    val description: String? = null,
    val price: Long,
    @SerialName("max_offer") val maxOffer: Long? = null,
    @SerialName("is_negotiable") val isNegotiable: Boolean = false,
)

private suspend fun updateIklan(
    itemId: String,
    sellerId: String,
    judul: String,
    deskripsi: String,
    harga: Long,
    maxOffer: Long?,
    photos: List<EditIklanPhoto>
) {
    supabase.from("items").update(
        ItemEditFields(
            title = judul,
            description = deskripsi.ifBlank { null },
            price = harga,
            maxOffer = maxOffer,
            isNegotiable = maxOffer != null,
        )
    ) {
        filter { eq("id", itemId) }
    }

    supabase.from("item_photos").delete {
        filter { eq("item_id", itemId) }
    }

    photos.forEachIndexed { index, photo ->
        val photoUrl = when (photo) {
            is EditIklanPhoto.Existing -> photo.url
            is EditIklanPhoto.New -> {
                val path = "$sellerId/$itemId/${UUID.randomUUID()}.jpg"
                supabase.storage.from("item-photos").upload(path, photo.bitmap.toJpegBytes()) {
                    contentType = ContentType.Image.JPEG
                }
                supabase.storage.from("item-photos").publicUrl(path)
            }
        }
        supabase.from("item_photos").insert(
            ItemPhoto(itemId = itemId, photoUrl = photoUrl, isCover = index == 0, sortOrder = index)
        )
    }
}

private fun Exception.toUbahIklanErrorMessage(): String = "Gagal menyimpan perubahan iklan"

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun UbahIklanScreenPreview() {
    BarkoskuTheme {
        UbahIklanScreen(itemId = "", onNavigateBack = {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun KonfirmasiUbahIklanDialogPreview() {
    BarkoskuTheme {
        KonfirmasiUbahIklanDialog(
            onDismiss = {},
            onSimpan = {},
            onPeriksaKembali = {}
        )
    }
}
