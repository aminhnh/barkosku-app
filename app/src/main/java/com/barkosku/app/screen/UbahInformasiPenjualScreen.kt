package com.barkosku.app.screen

import android.content.res.Configuration
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.barkosku.app.data.ITEM_PHOTO_MAX_SIDE
import com.barkosku.app.data.decodeScaledBitmap
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toJpegBytes
import com.barkosku.app.model.SellerProfile
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import com.barkosku.app.ui.theme.Shapes
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private sealed class EditSellerPhoto {
    data class Existing(val url: String) : EditSellerPhoto()
    data class New(val bitmap: ImageBitmap) : EditSellerPhoto()
}

private enum class PhotoTarget { BANNER, LOGO }

@Composable
fun UbahInformasiPenjualScreen(
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()

    var isLoading by remember { mutableStateOf(true) }
    var sellerId by remember { mutableStateOf<String?>(null) }
    var shopName by remember { mutableStateOf("") }
    var bannerPhoto by remember { mutableStateOf<EditSellerPhoto?>(null) }
    var logoPhoto by remember { mutableStateOf<EditSellerPhoto?>(null) }
    var hasChanges by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showKeluarDialog by remember { mutableStateOf(false) }
    var showFotoSheet by remember { mutableStateOf(false) }
    var activePhotoTarget by remember { mutableStateOf<PhotoTarget?>(null) }

    LaunchedEffect(Unit) {
        val userId = supabase.auth.currentUserOrNull()?.id
        sellerId = userId
        if (userId != null) {
            val profile = supabase.from("seller_profiles").select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<SellerProfile>()
            shopName = profile?.shopName ?: ""
            bannerPhoto = profile?.bannerUrl?.let { EditSellerPhoto.Existing(it) }
            logoPhoto = profile?.logoUrl?.let { EditSellerPhoto.Existing(it) }
        }
        isLoading = false
    }

    val attemptNavigateBack = {
        if (hasChanges) showKeluarDialog = true else onNavigateBack()
    }

    BackHandler(onBack = attemptNavigateBack)

    fun applyPickedPhoto(bitmap: Bitmap) {
        val photo = EditSellerPhoto.New(bitmap.asImageBitmap())
        when (activePhotoTarget) {
            PhotoTarget.BANNER -> bannerPhoto = photo
            PhotoTarget.LOGO -> logoPhoto = photo
            null -> return
        }
        hasChanges = true
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap -> bitmap?.let(::applyPickedPhoto) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { decodeScaledBitmap(context, it, ITEM_PHOTO_MAX_SIDE)?.let(::applyPickedPhoto) }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) cameraLauncher.launch(null) }

    fun dismissSheet() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { showFotoSheet = false }
    }

    fun openPicker(target: PhotoTarget) {
        activePhotoTarget = target
        showFotoSheet = true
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
            },
            title = if (activePhotoTarget == PhotoTarget.BANNER) "Ubah Foto Banner" else "Ubah Foto Profil"
        )
    }

    if (showKeluarDialog) {
        KeluarTanpaSimpanInformasiPenjualDialog(
            onDismiss = { showKeluarDialog = false },
            onYakin = {
                showKeluarDialog = false
                onNavigateBack()
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = BarkoskuScreen.UbahInformasiPenjual.title,
                authTopAppBarType = AuthTopAppBarType.PageTitle,
                canNavigateBack = true,
                onNavigateBack = attemptNavigateBack
            )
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
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                val banner = bannerPhoto
                val bannerModifier = Modifier
                    .height(150.dp)
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 18.dp)
                    .clip(Shapes.medium)
                if (banner is EditSellerPhoto.New) {
                    Image(
                        bitmap = banner.bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = bannerModifier
                    )
                } else {
                    SellerBannerImage(
                        bannerUrl = (banner as? EditSellerPhoto.Existing)?.url,
                        modifier = bannerModifier
                    )
                }
                EditPhotoBadge(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 26.dp),
                    onClick = { openPicker(PhotoTarget.BANNER) }
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Box {
                    val logo = logoPhoto
                    val logoModifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    if (logo is EditSellerPhoto.New) {
                        Image(
                            bitmap = logo.bitmap,
                            contentDescription = "Logo Toko",
                            contentScale = ContentScale.Crop,
                            modifier = logoModifier
                        )
                    } else {
                        SellerLogoImage(
                            logoUrl = (logo as? EditSellerPhoto.Existing)?.url,
                            contentDescription = "Logo Toko",
                            modifier = logoModifier
                        )
                    }
                    EditPhotoBadge(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        onClick = { openPicker(PhotoTarget.LOGO) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                SignupInputField(
                    labelText = "Nama Toko",
                    inputText = "Tulis nama tokomu",
                    value = shopName,
                    capitalization = KeyboardCapitalization.Words
                ) { shopName = it; hasChanges = true }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = RedTertiary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
            }

            Button(
                onClick = {
                    val currentSellerId = sellerId
                    if (currentSellerId == null) {
                        errorMessage = "Sesi tidak ditemukan. Silakan masuk kembali."
                    } else {
                        scope.launch {
                            errorMessage = null
                            isSaving = true
                            try {
                                updateSellerInfo(
                                    sellerId = currentSellerId,
                                    shopName = shopName,
                                    bannerPhoto = bannerPhoto,
                                    logoPhoto = logoPhoto,
                                )
                                hasChanges = false
                                onSaved()
                            } catch (e: Exception) {
                                errorMessage = e.toUbahInformasiPenjualErrorMessage()
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                },
                enabled = hasChanges && shopName.isNotBlank() && !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BluePrimary,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFE9EDFB),
                    disabledContentColor = Color(0xFFAEB4C9)
                ),
                shape = shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = if (isSaving) "Menyimpan..." else "Simpan Perubahan",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EditPhotoBadge(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(BluePrimary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CameraAlt,
            contentDescription = "Ubah foto",
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun KeluarTanpaSimpanInformasiPenjualDialog(
    onDismiss: () -> Unit,
    onYakin: () -> Unit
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
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Kamu yakin ingin keluar?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Semua perubahan yang kamu lakukan tidak akan tersimpan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = onYakin,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = "Yakin", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, BluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = "Batalkan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Serializable
private data class SellerInfoUpdateFields(
    @SerialName("shop_name") val shopName: String,
    @SerialName("banner_url") val bannerUrl: String?,
    @SerialName("logo_url") val logoUrl: String?,
)

private suspend fun updateSellerInfo(
    sellerId: String,
    shopName: String,
    bannerPhoto: EditSellerPhoto?,
    logoPhoto: EditSellerPhoto?,
) {
    suspend fun resolveUrl(photo: EditSellerPhoto?, folder: String): String? = when (photo) {
        null -> null
        is EditSellerPhoto.Existing -> photo.url
        is EditSellerPhoto.New -> {
            val path = "$sellerId/$folder/${UUID.randomUUID()}.jpg"
            supabase.storage.from("seller-photos").upload(path, photo.bitmap.toJpegBytes()) {
                contentType = ContentType.Image.JPEG
            }
            supabase.storage.from("seller-photos").publicUrl(path)
        }
    }

    supabase.from("seller_profiles").update(
        SellerInfoUpdateFields(
            shopName = shopName,
            bannerUrl = resolveUrl(bannerPhoto, "banner"),
            logoUrl = resolveUrl(logoPhoto, "logo"),
        )
    ) {
        filter { eq("id", sellerId) }
    }
}

private fun Exception.toUbahInformasiPenjualErrorMessage(): String = "Gagal menyimpan informasi penjual"

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun UbahInformasiPenjualScreenPreview() {
    BarkoskuTheme {
        UbahInformasiPenjualScreen(onNavigateBack = {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun KeluarTanpaSimpanInformasiPenjualDialogPreview() {
    BarkoskuTheme {
        KeluarTanpaSimpanInformasiPenjualDialog(
            onDismiss = {},
            onYakin = {}
        )
    }
}
