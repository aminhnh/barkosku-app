package com.barkosku.app.screen

import android.content.res.Configuration
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.barkosku.app.data.MAX_STOCK_DIGITS
import com.barkosku.app.data.MAX_MONEY_DIGITS
import com.barkosku.app.R
import com.barkosku.app.data.MAX_PENAWARAN_HELPER_TEXT
import com.barkosku.app.data.MAX_PENAWARAN_TOO_HIGH_MESSAGE
import com.barkosku.app.data.TambahIklanDraftStore
import com.barkosku.app.data.TambahIklanRoutingContext
import com.barkosku.app.data.clearItemPhotos
import com.barkosku.app.data.copyToLocalJpeg
import com.barkosku.app.data.createCameraPhotoUri
import com.barkosku.app.data.RupiahThousandsVisualTransformation
import com.barkosku.app.data.itemConditionToDbValue
import com.barkosku.app.data.recoverCameraPhotoUri
import com.barkosku.app.data.supabase
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import com.barkosku.app.ui.view_model.TambahIklanViewModel
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val MAX_PHOTOS = 8

@Composable
fun TambahIklanScreen(
    onNavigateBack: () -> Unit,
    selectedKategoriId: String = "",
    selectedKategoriName: String = "",
    selectedSubKategoriId: String = "",
    selectedSubKategoriName: String = "",
    adAddressText: String? = null,
    adKelurahanDesaId: String? = null,
    adLatitude: Double? = null,
    adLongitude: Double? = null,
    onNavigateToKategori: () -> Unit = {},
    onNavigateToSubKategori: () -> Unit = {},
    onNavigateToLocationSetup: () -> Unit = {},
    onNavigateToAdLocationPicker: () -> Unit = {},
    onPostIklan: (String) -> Unit = {},
    viewModel: TambahIklanViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()
    var showFotoSheet by rememberSaveable { mutableStateOf(false) }
    val deskripsiFocusRequester = remember { FocusRequester() }
    val maxPenawaranFocusRequester = remember { FocusRequester() }
    val stokFocusRequester = remember { FocusRequester() }
    var showKonfirmasiDialog by rememberSaveable { mutableStateOf(false) }
    var showUbahLokasiDialog by rememberSaveable { mutableStateOf(false) }

    val uiState by viewModel.uiState.collectAsState()

    var hasCheckedDraft by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val isFreshState = uiState.judulIklan.isBlank() && uiState.deskripsiProduk.isBlank() &&
            uiState.hargaProduk.isBlank() && uiState.maxPenawaran.isBlank() &&
            uiState.stokProduk.isBlank() && uiState.kondisiProduk.isBlank() &&
            uiState.photoUris.isEmpty()
        if (isFreshState) {
            val interruptedDraft = TambahIklanDraftStore.load(context)
                ?.takeIf { !it.pendingCameraUri.isNullOrBlank() }
            if (interruptedDraft == null) {
                TambahIklanDraftStore.clear(context)
            } else {
                viewModel.onJudulChange(interruptedDraft.judulIklan)
                viewModel.onDeskripsiChange(interruptedDraft.deskripsiProduk)
                viewModel.onHargaChange(interruptedDraft.hargaProduk)
                viewModel.onMaxPenawaranChange(interruptedDraft.maxPenawaran)
                viewModel.onStokChange(interruptedDraft.stokProduk)
                viewModel.onKondisiSelect(interruptedDraft.kondisiProduk)
                interruptedDraft.photoUris.forEach { viewModel.addPhotoUri(it) }
                interruptedDraft.pendingCameraUri
                    ?.let { recoverCameraPhotoUri(context, it) }
                    ?.toString()
                    ?.takeIf { it !in viewModel.uiState.value.photoUris && viewModel.uiState.value.photoUris.size < MAX_PHOTOS }
                    ?.let(viewModel::addPhotoUri)
            }
        }
        hasCheckedDraft = true
    }
    val routing = TambahIklanRoutingContext(
        kategoriId = selectedKategoriId,
        kategoriName = selectedKategoriName,
        subKategoriId = selectedSubKategoriId,
        subKategoriName = selectedSubKategoriName,
        adAddressText = adAddressText,
        adKelurahanDesaId = adKelurahanDesaId,
        adLatitude = adLatitude,
        adLongitude = adLongitude,
    )
    LaunchedEffect(uiState, routing) {
        if (hasCheckedDraft) {
            TambahIklanDraftStore.save(context, uiState, routing)
        }
    }

    fun discardDraftAndNavigateBack() {
        TambahIklanDraftStore.clear(context)
        clearItemPhotos(context)
        onNavigateBack()
    }
    BackHandler(onBack = ::discardDraftAndNavigateBack)

    val hargaSetelahPenawaran = ((uiState.hargaProduk.toLongOrNull() ?: 0L) - (uiState.maxPenawaran.toLongOrNull() ?: 0L)).coerceAtLeast(0L)

    val isFormValid = selectedKategoriId.isNotBlank() &&
        selectedSubKategoriId.isNotBlank() &&
        uiState.judulIklan.isNotBlank() &&
        uiState.deskripsiProduk.isNotBlank() &&
        uiState.hargaProduk.isNotBlank() &&
        uiState.stokProduk.isNotBlank() &&
        uiState.kondisiProduk.isNotBlank() &&
        uiState.photoUris.isNotEmpty() &&
        !uiState.isMaxPenawaranTooHigh &&
        !uiState.isPosting

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val pendingUri = viewModel.uiState.value.pendingCameraUri
        if (success && pendingUri != null) {
            viewModel.addPhotoUri(pendingUri)
        }
        viewModel.setPendingCameraUri(null)
    }

    fun launchCamera() {
        val uri = createCameraPhotoUri(context)
        viewModel.setPendingCameraUri(uri.toString())
        cameraLauncher.launch(uri)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remainingSlots = (MAX_PHOTOS - viewModel.uiState.value.photoUris.size).coerceAtLeast(0)
            scope.launch {
                uris.take(remainingSlots).forEach { picked ->
                    val localUri = withContext(Dispatchers.IO) { copyToLocalJpeg(context, picked) }
                    localUri?.let { viewModel.addPhotoUri(it.toString()) }
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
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
                    launchCamera()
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
        KonfirmasiPostingDialog(
            onDismiss = { showKonfirmasiDialog = false },
            onPosting = {
                showKonfirmasiDialog = false
                val userId = supabase.auth.currentUserOrNull()?.id
                val condition = itemConditionToDbValue(uiState.kondisiProduk)
                if (userId == null || condition == null) {
                    viewModel.setPostError("Sesi tidak ditemukan. Silakan masuk kembali.")
                } else {
                    viewModel.postIklan(
                        contentResolver = context.contentResolver,
                        sellerId = userId,
                        kelurahanDesaId = adKelurahanDesaId ?: uiState.sellerProfile?.kelurahanDesaId,
                        latitude = adLatitude ?: uiState.sellerProfile?.latitude,
                        longitude = adLongitude ?: uiState.sellerProfile?.longitude,
                        categoryId = selectedSubKategoriId,
                        condition = condition,
                        onSuccess = { itemId ->
                            TambahIklanDraftStore.clear(context)
                            clearItemPhotos(context)
                            onPostIklan(itemId)
                        }
                    )
                }
            },
            onPeriksaKembali = { showKonfirmasiDialog = false }
        )
    }

    if (showUbahLokasiDialog) {
        UbahLokasiIklanDialog(
            onDismiss = { showUbahLokasiDialog = false },
            onUbahLokasi = {
                showUbahLokasiDialog = false
                onNavigateToAdLocationPicker()
            }
        )
    }

    Scaffold(
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = BarkoskuScreen.TambahIklan.title,
                authTopAppBarType = AuthTopAppBarType.PageTitle,
                canNavigateBack = true,
                onNavigateBack = ::discardDraftAndNavigateBack
            )
        },
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column {
                    if (uiState.postError != null) {
                        Text(
                            text = uiState.postError!!,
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
                            text = if (uiState.isPosting) "Memposting..." else "Posting Iklan",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Spacer(Modifier.height(20.dp))

                FotoSection(
                    photos = uiState.photoUris,
                    onAddFotoClick = { showFotoSheet = true },
                    onRemoveFoto = { index -> viewModel.removePhotoAt(index) },
                    onSetCoverFoto = { index -> viewModel.setCoverPhoto(index) }
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Kategori Produk", required = true)
                AdFormSubtitle("Pilih kategori sesuai produkmu.")
                AdSelectorRow(
                    value = selectedKategoriName,
                    placeholder = "Pilih kategori produk",
                    onClick = onNavigateToKategori
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Sub Kategori Produk", required = true)
                AdFormSubtitle("Pilih sub kategori berdasarkan kategori produk")
                AdSelectorRow(
                    value = selectedSubKategoriName,
                    placeholder = "Pilih sub kategori produk",
                    onClick = onNavigateToSubKategori,
                    enabled = selectedKategoriId.isNotBlank()
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(
                    label = "Judul Iklan",
                    required = true,
                    counter = "${uiState.judulIklan.length}/50"
                )
                AdFormSubtitle("Sebutkan merek ataupun keterangan produk")
                OutlinedTextField(
                    value = uiState.judulIklan,
                    onValueChange = viewModel::onJudulChange,
                    singleLine = true,
                    shape = shapes.medium,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { deskripsiFocusRequester.requestFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(
                    label = "Deskripsi Produk",
                    required = true,
                    counter = "${uiState.deskripsiProduk.length}/2000"
                )
                AdFormSubtitle("Deskripsikan produkmu sebaik mungkin untuk menarik pembeli")
                OutlinedTextField(
                    value = uiState.deskripsiProduk,
                    onValueChange = viewModel::onDeskripsiChange,
                    minLines = 5,
                    shape = shapes.medium,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(deskripsiFocusRequester)
                        .padding(bottom = 20.dp)
                )
            }

            Spacer(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Harga Produk", required = true)
                AdCurrencyInputField(
                    value = uiState.hargaProduk,
                    onValueChange = viewModel::onHargaChange,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(onNext = { maxPenawaranFocusRequester.requestFocus() })
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Maksimal Jumlah Penawaran")
                AdCurrencyInputField(
                    value = uiState.maxPenawaran,
                    onValueChange = viewModel::onMaxPenawaranChange,
                    errorMessage = if (uiState.isMaxPenawaranTooHigh) MAX_PENAWARAN_TOO_HIGH_MESSAGE else null,
                    helperText = MAX_PENAWARAN_HELPER_TEXT,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(onNext = { stokFocusRequester.requestFocus() }),
                    modifier = Modifier.focusRequester(maxPenawaranFocusRequester)
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Harga Produk Setelah Penawaran")
                AdCurrencyInputField(
                    value = if (hargaSetelahPenawaran == 0L) "" else hargaSetelahPenawaran.toString(),
                    onValueChange = {},
                    enabled = false
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Stok Produk", required = true)
                OutlinedTextField(
                    value = uiState.stokProduk,
                    onValueChange = { viewModel.onStokChange(it.filter(Char::isDigit).take(MAX_STOCK_DIGITS)) },
                    singleLine = true,
                    shape = shapes.medium,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(stokFocusRequester)
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Kondisi Produk", required = true)
                Spacer(Modifier.height(8.dp))
                AdKondisiProdukGroup(
                    selected = uiState.kondisiProduk,
                    onSelect = viewModel::onKondisiSelect
                )

                Spacer(Modifier.height(20.dp))

                AdFormSectionLabel(label = "Lokasi Iklan", required = true)
                AdFormSubtitle("Default menggunakan lokasi tokomu, ketuk untuk mengubah")
                Spacer(Modifier.height(8.dp))
                AdSelectorRow(
                    value = adAddressText ?: uiState.sellerProfile?.addressText ?: "",
                    placeholder = "Alamat tokomu belum diatur",
                    enabled = true,
                    onClick = {
                        if (uiState.sellerProfile?.addressText.isNullOrBlank() && adAddressText == null) {
                            onNavigateToLocationSetup()
                        } else {
                            showUbahLokasiDialog = true
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = BluePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun SuccessToast(message: String, modifier: Modifier = Modifier) {
    Surface(
        shape = shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF22C55E),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun KonfirmasiPostingDialog(
    onDismiss: () -> Unit,
    onPosting: () -> Unit,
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
                    Image(
                        painter = painterResource(R.drawable.fashion_sale_offer),
                        contentDescription = null,
                        modifier = Modifier.size(188.dp)
                    )

                    Spacer(Modifier.height(20.dp))

                    Text(
                        text = "Posting Iklanmu Sekarang?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Pastikan data yang kamu masukkan sudah sesuai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = onPosting,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Posting", fontWeight = FontWeight.SemiBold)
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

@Composable
private fun UbahLokasiIklanDialog(
    onDismiss: () -> Unit,
    onUbahLokasi: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(40.dp)
                )

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Ubah Lokasi Iklan Ini?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Secara default, lokasi iklan mengikuti lokasi tokomu. Kamu bisa memilih lokasi lain khusus untuk iklan ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onUbahLokasi,
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                    shape = shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Ubah Lokasi", fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(2.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, BluePrimary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                    shape = shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Batal", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun FotoSourceBottomSheet(
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onAmbilGambar: () -> Unit,
    onPilihDariGaleri: () -> Unit,
    title: String = "Tambah Foto Produk"
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        FotoSourceBottomSheetContent(
            onDismiss = onDismiss,
            onAmbilGambar = onAmbilGambar,
            onPilihDariGaleri = onPilihDariGaleri,
            title = title
        )
    }
}

@Composable
private fun FotoSourceBottomSheetContent(
    onDismiss: () -> Unit,
    onAmbilGambar: () -> Unit,
    onPilihDariGaleri: () -> Unit,
    title: String = "Tambah Foto Produk"
) {
    Row(
        modifier = Modifier.padding(start = 4.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDismiss) {
            Icon(imageVector = Icons.Filled.Close, contentDescription = null)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
    ) {
        FotoSourceTile(
            icon = Icons.Outlined.CameraAlt,
            label = "Ambil Gambar",
            onClick = onAmbilGambar
        )
        FotoSourceTile(
            icon = Icons.Outlined.Image,
            label = "Pilih dari Galeri",
            onClick = onPilihDariGaleri
        )
    }
    Spacer(Modifier.height(16.dp).navigationBarsPadding())
}

@Composable
private fun FotoSourceTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(72.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawInsetDashedRoundRect(
                    strokeWidth = 1.5.dp.toPx(),
                    dashLength = 10f,
                    gapLength = 8f
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BluePrimary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun DrawScope.drawInsetDashedRoundRect(strokeWidth: Float, dashLength: Float, gapLength: Float) {
    val color = Color(0xFF0A5ECC)
    val inset = strokeWidth / 2
    val radius = 8.dp.toPx() - inset
    val left = inset
    val top = inset
    val right = size.width - inset
    val bottom = size.height - inset

    val straightLength = right - left - 2 * radius
    val dashCount = ((straightLength + gapLength) / (dashLength + gapLength)).roundToInt().coerceAtLeast(2)
    val fittedGap = (straightLength - dashCount * dashLength) / (dashCount - 1)
    val dashed = PathEffect.dashPathEffect(floatArrayOf(dashLength, fittedGap), 0f)

    drawLine(color, Offset(left + radius, top), Offset(right - radius, top), strokeWidth, pathEffect = dashed)
    drawLine(color, Offset(left + radius, bottom), Offset(right - radius, bottom), strokeWidth, pathEffect = dashed)
    drawLine(color, Offset(left, top + radius), Offset(left, bottom - radius), strokeWidth, pathEffect = dashed)
    drawLine(color, Offset(right, top + radius), Offset(right, bottom - radius), strokeWidth, pathEffect = dashed)

    val arcSize = Size(2 * radius, 2 * radius)
    val arcStyle = Stroke(width = strokeWidth)
    drawArc(color, 180f, 90f, false, Offset(left, top), arcSize, style = arcStyle)
    drawArc(color, 270f, 90f, false, Offset(right - 2 * radius, top), arcSize, style = arcStyle)
    drawArc(color, 0f, 90f, false, Offset(right - 2 * radius, bottom - 2 * radius), arcSize, style = arcStyle)
    drawArc(color, 90f, 90f, false, Offset(left, bottom - 2 * radius), arcSize, style = arcStyle)
}

@Composable
private fun rememberPhotoBitmap(uriString: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(uriString) {
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
                BitmapFactory.decodeStream(it)
            }?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
private fun FotoSection(
    photos: List<String>,
    onAddFotoClick: () -> Unit,
    onRemoveFoto: (Int) -> Unit,
    onSetCoverFoto: (Int) -> Unit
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
            text = "${photos.size}/$MAX_PHOTOS",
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
            val bitmap = rememberPhotoBitmap(photo)
            Box(modifier = Modifier.size(80.dp)) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(shapes.medium)
                            .clickable(enabled = index != 0) { onSetCoverFoto(index) }
                    )
                }
                if (index == 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Color.Black.copy(alpha = 0.45f),
                                androidx.compose.foundation.shape.RoundedCornerShape(
                                    bottomStart = 8.dp,
                                    bottomEnd = 8.dp
                                )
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

        if (photos.size < MAX_PHOTOS) {
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(shapes.medium)
                        .clickable(onClick = onAddFotoClick)
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawInsetDashedRoundRect(
                        strokeWidth = 1.dp.toPx(),
                        dashLength = 8f,
                        gapLength = 6f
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
internal fun AdFormSectionLabel(
    label: String,
    required: Boolean = false,
    counter: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = buildAnnotatedString {
                append(label)
                if (required) {
                    withStyle(SpanStyle(color = RedTertiary, fontWeight = FontWeight.SemiBold)) {
                        append(" *")
                    }
                }
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        if (counter != null) {
            Text(
                text = counter,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun AdFormSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun AdSelectorRow(
    value: String,
    placeholder: String = "",
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(if (!enabled) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, shapes.medium)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            val isEmpty = value.isEmpty()
            Text(
                text = if (isEmpty && placeholder.isNotEmpty()) placeholder else value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (!enabled || isEmpty) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (!enabled) 0.5f else 1f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun AdCurrencyInputField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean = true,
    errorMessage: String? = null,
    helperText: String? = null,
    imeAction: ImeAction = ImeAction.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(MAX_MONEY_DIGITS)) },
        enabled = enabled,
        isError = errorMessage != null,
        supportingText = (errorMessage ?: helperText)?.let { { Text(it) } },
        prefix = {
            Text(
                text = "Rp",
                fontWeight = FontWeight.Medium,
                color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        visualTransformation = RupiahThousandsVisualTransformation,
        singleLine = true,
        shape = shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        keyboardActions = keyboardActions,
        colors = if (!enabled) OutlinedTextFieldDefaults.colors(
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledBorderColor = MaterialTheme.colorScheme.outline,
            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        ) else OutlinedTextFieldDefaults.colors(),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun AdKondisiProdukGroup(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf("Baru", "Seperti Baru", "Jarang Dipakai", "Sering Dipakai")
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            options.take(2).forEach { option ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outline, shapes.medium)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == option,
                        onClick = { onSelect(option) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = BluePrimary,
                            unselectedColor = MaterialTheme.colorScheme.outline
                        )
                    )
                    Text(text = option, fontSize = 14.sp)
                }
                if (option == options[0]) Spacer(Modifier.width(8.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            options.drop(2).forEach { option ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outline, shapes.medium)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == option,
                        onClick = { onSelect(option) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = BluePrimary,
                            unselectedColor = MaterialTheme.colorScheme.outline
                        )
                    )
                    Text(text = option, fontSize = 14.sp)
                }
                if (option == options[2]) Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun TambahIklanScreenPreview() {
    BarkoskuTheme {
        TambahIklanScreen(onNavigateBack = {}, viewModel = TambahIklanViewModel(SavedStateHandle()))
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun FotoSourceBottomSheetPreview() {
    BarkoskuTheme {
        FotoSourceBottomSheetContent(
            onDismiss = {},
            onAmbilGambar = {},
            onPilihDariGaleri = {}
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun KonfirmasiPostingDialogPreview() {
    BarkoskuTheme {
        KonfirmasiPostingDialog(
            onDismiss = {},
            onPosting = {},
            onPeriksaKembali = {}
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun UbahLokasiIklanDialogPreview() {
    BarkoskuTheme {
        UbahLokasiIklanDialog(
            onDismiss = {},
            onUbahLokasi = {}
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SuccessToastPreview() {
    BarkoskuTheme {
        SuccessToast(message = "Iklan berhasil diposting")
    }
}
