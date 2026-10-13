package com.barkosku.app.screen

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.barkosku.app.data.isValidIndonesiaE164
import com.barkosku.app.data.INVALID_PHONE_MESSAGE
import com.barkosku.app.R
import com.barkosku.app.data.decodeScaledBitmap
import com.barkosku.app.data.genderToDbValue
import com.barkosku.app.data.genderToDisplay
import com.barkosku.app.data.isoDateToMillis
import com.barkosku.app.data.millisToIsoDate
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toE164
import com.barkosku.app.data.toJpegBytes
import com.barkosku.app.data.toLocalPhoneNumber
import com.barkosku.app.model.Profile
import com.barkosku.app.model.ProfilePhotoUpdate
import com.barkosku.app.model.ProfileUpdate
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.launch
import java.util.UUID

private const val PROFILE_PHOTO_MAX_SIDE = 512

@Composable
fun UbahProfilScreen(
    onNavigateBack: () -> Unit
) {
    var hasChanges by remember { mutableStateOf(false) }
    var showKeluarDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<Profile?>(null) }
    var authEmail by remember { mutableStateOf("") }
    var newPhoto by remember { mutableStateOf<ImageBitmap?>(null) }
    var showFotoSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val fotoSheetState = rememberModalBottomSheetState()

    fun applyPickedPhoto(bitmap: Bitmap?) {
        if (bitmap == null) {
            errorMessage = "Gagal membaca foto"
            return
        }
        newPhoto = bitmap.asImageBitmap()
        errorMessage = null
        hasChanges = true
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap -> bitmap?.let(::applyPickedPhoto) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { applyPickedPhoto(decodeScaledBitmap(context, it, PROFILE_PHOTO_MAX_SIDE)) }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) cameraLauncher.launch(null) }

    fun dismissFotoSheet() {
        coroutineScope.launch { fotoSheetState.hide() }.invokeOnCompletion { showFotoSheet = false }
    }

    if (showFotoSheet) {
        FotoSourceBottomSheet(
            sheetState = fotoSheetState,
            onDismiss = ::dismissFotoSheet,
            onAmbilGambar = {
                dismissFotoSheet()
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    cameraLauncher.launch(null)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onPilihDariGaleri = {
                dismissFotoSheet()
                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            title = "Ubah Foto Profil"
        )
    }

    LaunchedEffect(Unit) {
        try {
            val userId = supabase.auth.currentUserOrNull()?.id
            if (userId != null) {
                profile = supabase.from("profiles").select {
                    filter { eq("id", userId) }
                }.decodeSingle<Profile>()
                authEmail = supabase.auth.currentUserOrNull()?.email ?: ""
            }
        } catch (e: Exception) {
            errorMessage = "Gagal memuat profil"
        } finally {
            isLoading = false
        }
    }

    val attemptNavigateBack = {
        if (hasChanges) showKeluarDialog = true else onNavigateBack()
    }

    BackHandler(onBack = attemptNavigateBack)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = R.string.page_title_ubah_profil,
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

        val scrollState = rememberScrollState()

        var name by remember { mutableStateOf(profile?.fullName ?: "") }
        var gender by remember { mutableStateOf(profile?.gender) }
        var dateOfBirthMillis by remember { mutableStateOf(profile?.dateOfBirth?.let { isoDateToMillis(it) }) }
        var phoneNumber by remember { mutableStateOf(toLocalPhoneNumber(profile?.phoneNumber)) }
        var phoneError by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(horizontal = dimensionResource(R.dimen.padding_medium))
                .padding(top = 20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                val avatarModifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable(enabled = !isSaving) { showFotoSheet = true }
                val pickedPhoto = newPhoto
                if (pickedPhoto != null) {
                    Image(
                        bitmap = pickedPhoto,
                        contentDescription = "Foto Profil",
                        contentScale = ContentScale.Crop,
                        modifier = avatarModifier
                    )
                } else {
                    SellerLogoImage(
                        logoUrl = profile?.photoUrl,
                        contentDescription = "Foto Profil",
                        modifier = avatarModifier
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Ubah Foto Profil",
                    color = BluePrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable(enabled = !isSaving) { showFotoSheet = true }
                )
            }

            Column(
                modifier = Modifier
                    .padding(bottom = 28.dp)
            ) {
                SignupInputField(
                    "Nama", "Tulis nama lengkapmu", name,
                    capitalization = KeyboardCapitalization.Words
                ) { name = it; hasChanges = true }
                DropdownInput(
                    "Jenis Kelamin", "Pilih jenis kelamin",
                    initialValue = genderToDisplay(profile?.gender),
                    onValueChange = { gender = genderToDbValue(it); hasChanges = true }
                )
                DatePickerInputField(
                    "Tanggal Lahir",
                    initialDateMillis = dateOfBirthMillis,
                    onValueChange = { dateOfBirthMillis = it; hasChanges = true }
                )
                SignupInputField("Email", "", authEmail, enabled = false, onValueChange = {})
                SignupInputField(
                    "Nomor Handphone", "Masukkan nomor handphone", phoneNumber,
                    keyboardType = KeyboardType.Phone,
                    errorText = phoneError
                ) { phoneNumber = it; phoneError = null; hasChanges = true }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Button(
                onClick = {
                    val phoneE164 = toE164(phoneNumber)
                    if (phoneNumber.isNotBlank() && !isValidIndonesiaE164(phoneE164)) {
                        phoneError = INVALID_PHONE_MESSAGE
                        return@Button
                    }
                    coroutineScope.launch {
                        isSaving = true
                        try {
                            val userId = supabase.auth.currentUserOrNull()?.id
                                ?: throw IllegalStateException("Tidak ada sesi aktif")
                            val photo = newPhoto
                            if (photo != null) {
                                val path = "$userId/profile/${UUID.randomUUID()}.jpg"
                                supabase.storage.from("seller-photos").upload(path, photo.toJpegBytes()) {
                                    contentType = ContentType.Image.JPEG
                                }
                                val photoUrl = supabase.storage.from("seller-photos").publicUrl(path)
                                supabase.from("profiles").update(ProfilePhotoUpdate(photoUrl)) {
                                    filter { eq("id", userId) }
                                }
                                profile = profile?.copy(photoUrl = photoUrl)
                                newPhoto = null
                            }
                            supabase.from("profiles").update(
                                ProfileUpdate(
                                    fullName = name,
                                    gender = gender,
                                    dateOfBirth = dateOfBirthMillis?.let { millisToIsoDate(it) },
                                    phoneNumber = phoneE164,
                                )
                            ) {
                                filter { eq("id", userId) }
                            }
                            hasChanges = false
                            errorMessage = null
                        } catch (e: Exception) {
                            errorMessage = "Gagal menyimpan profil"
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = hasChanges && !isSaving,
                shape = shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Profil")
            }
        }
    }

    if (showKeluarDialog) {
        KeluarTanpaSimpanDialog(
            onDismiss = { showKeluarDialog = false },
            onYakin = {
                showKeluarDialog = false
                onNavigateBack()
            }
        )
    }
}

@Composable
private fun KeluarTanpaSimpanDialog(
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
                        fontSize = 18.sp,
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

@Composable
fun UbahProfilScreen2() {
    BarkoskuTheme {
        UbahProfilScreen(onNavigateBack = {})
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun UbahProfilScreenPreview() {
    UbahProfilScreen2()
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun KeluarTanpaSimpanDialogPreview() {
    BarkoskuTheme {
        KeluarTanpaSimpanDialog(
            onDismiss = {},
            onYakin = {}
        )
    }
}
