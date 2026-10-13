package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.barkosku.app.R
import com.barkosku.app.data.RegionRepository
import com.barkosku.app.data.supabase
import com.barkosku.app.model.Profile
import com.barkosku.app.model.Region
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.view_model.SignupViewModel
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from


@Composable
fun SellerSignupScreen(
    viewModel: SignupViewModel = viewModel(),
    onNavigateToLocationPicker: () -> Unit = {},
    onNextButtonClick: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = BarkoskuScreen.SellerSignup.title,
                authTopAppBarType = AuthTopAppBarType.Logo
            )
        },
    ) { innerPadding ->
        val scrollState = rememberScrollState()
        val uiState by viewModel.uiState.collectAsState()

        var name by remember { mutableStateOf(uiState.shopName) }
        var phoneNumber by remember { mutableStateOf("") }

        LaunchedEffect(Unit) {
            if (uiState.shopName.isBlank()) {
                val accountName = uiState.fullName.ifBlank {
                    val userId = supabase.auth.currentUserOrNull()?.id
                    userId?.let { id ->
                        supabase.from("profiles").select {
                            filter { eq("id", id) }
                        }.decodeSingleOrNull<Profile>()?.fullName
                    }.orEmpty()
                }
                if (accountName.isNotBlank()) {
                    val defaultShopName = "Toko $accountName"
                    name = defaultShopName
                    viewModel.onShopNameChange(defaultShopName)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(horizontal = dimensionResource(R.dimen.padding_medium))
                .padding(top = 20.dp)
        ) {
            Text(
                text = "Buat Profil Penjual",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .padding(bottom = 20.dp)
            )
            Column(
                modifier = Modifier
                    .padding(bottom = 28.dp)
            ) {
                SignupInputField(
                    "Nama Toko", "Tulis nama profil penjualmu", name,
                    capitalization = KeyboardCapitalization.Words
                ) {
                    name = it
                    viewModel.onShopNameChange(it)
                }

                Text(
                    text = "Lokasi Penjual",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = uiState.addressText,
                    placeholder = {
                        Text(
                            text = "Pilih lokasi",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.ArrowForwardIos,
                            contentDescription = "Pilih lokasi"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null
                        )
                    },
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    shape = shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(pass = PointerEventPass.Initial)
                                val upEvent = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                                if (upEvent != null) {
                                    onNavigateToLocationPicker()
                                }
                            }
                        }
                        .padding(bottom = 16.dp)
                )

                Button(
                    onClick = { onNextButtonClick() },
                    enabled = name.isNotBlank() && uiState.addressText.isNotBlank(),
                    shape = shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text("Buat Profil Penjual")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SellerSignupScreenPreview() {
    BarkoskuTheme {
        SellerSignupScreen() {}
    }
}

@Composable
fun SellerSignupLocationScreen(
    viewModel: SignupViewModel = viewModel(),
    onNextButtonClick: () -> Unit
) {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                AuthTopAppBar(
                    currentScreenTitle = BarkoskuScreen.SellerSignupLocation.title,
                    authTopAppBarType = AuthTopAppBarType.PageTitle,
                    canNavigateBack = true
                )
            },
        ) { innerPadding ->
            val scrollState = rememberScrollState()
            val uiState by viewModel.uiState.collectAsState()

            var address by remember { mutableStateOf(uiState.addressText) }

            var provinsi by remember { mutableStateOf(uiState.provinsi) }
            var kabupatenKota by remember { mutableStateOf(uiState.kabupatenKota) }
            var kecamatan by remember { mutableStateOf(uiState.kecamatan) }
            var kelurahanDesa by remember { mutableStateOf(uiState.kelurahanDesa) }

            var provinsiOptions by remember { mutableStateOf<List<Region>>(emptyList()) }
            var kabupatenKotaOptions by remember { mutableStateOf<List<Region>>(emptyList()) }
            var kecamatanOptions by remember { mutableStateOf<List<Region>>(emptyList()) }
            var kelurahanDesaOptions by remember { mutableStateOf<List<Region>>(emptyList()) }

            LaunchedEffect(Unit) {
                provinsiOptions = RegionRepository.getRegions(parentId = null)
            }

            var provinsiEffectRanOnce by remember { mutableStateOf(false) }
            LaunchedEffect(provinsi) {
                if (provinsiEffectRanOnce) kabupatenKota = null
                provinsiEffectRanOnce = true
                kabupatenKotaOptions = provinsi?.let { RegionRepository.getRegions(it.id) } ?: emptyList()
            }

            var kabupatenKotaEffectRanOnce by remember { mutableStateOf(false) }
            LaunchedEffect(kabupatenKota) {
                if (kabupatenKotaEffectRanOnce) kecamatan = null
                kabupatenKotaEffectRanOnce = true
                kecamatanOptions = kabupatenKota?.let { RegionRepository.getRegions(it.id) } ?: emptyList()
            }

            var kecamatanEffectRanOnce by remember { mutableStateOf(false) }
            LaunchedEffect(kecamatan) {
                if (kecamatanEffectRanOnce) kelurahanDesa = null
                kecamatanEffectRanOnce = true
                kelurahanDesaOptions = kecamatan?.let { RegionRepository.getRegions(it.id) } ?: emptyList()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(innerPadding)
                    .padding(horizontal = dimensionResource(R.dimen.padding_medium))
                    .padding(top = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(bottom = 28.dp)
                ) {
                    Text(
                        text = "Lokasi Penjual",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = address,
                        placeholder = {
                            Text(
                                text = "Alamat lengkap (jalan, nomor rumah, dsb.)",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null
                            )
                        },
                        onValueChange = {
                            address = it
                            viewModel.onAddressTextChange(it)
                        },
                        singleLine = true,
                        shape = shapes.medium,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )

                    RegionDropdownInput(
                        "Provinsi", "Pilih provinsi",
                        options = provinsiOptions,
                        selected = provinsi,
                        onSelect = { provinsi = it }
                    )
                    RegionDropdownInput(
                        "Kota", "Pilih kota",
                        options = kabupatenKotaOptions,
                        selected = kabupatenKota,
                        enabled = provinsi != null,
                        onSelect = { kabupatenKota = it }
                    )
                    RegionDropdownInput(
                        "Kecamatan", "Pilih kecamatan",
                        options = kecamatanOptions,
                        selected = kecamatan,
                        enabled = kabupatenKota != null,
                        onSelect = { kecamatan = it }
                    )
                    RegionDropdownInput(
                        "Kelurahan", "Pilih kelurahan",
                        options = kelurahanDesaOptions,
                        selected = kelurahanDesa,
                        enabled = kecamatan != null,
                        onSelect = {
                            kelurahanDesa = it
                            viewModel.onKelurahanDesaChange(it)
                        }
                    )

                    if (uiState.errorMessage != null) {
                        Text(
                            text = uiState.errorMessage!!,
                            color = Color.Red,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Button(
                        onClick = { viewModel.completeSellerSignup(onSuccess = onNextButtonClick) },
                        enabled = !uiState.isLoading &&
                            address.isNotBlank() &&
                            provinsi != null &&
                            kabupatenKota != null &&
                            kecamatan != null &&
                            kelurahanDesa != null,
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Text(if (uiState.isLoading) "Memproses..." else "Buat Profil Penjual")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SellerSignupLocationScreenPreview() {
    BarkoskuTheme {
        SellerSignupLocationScreen() {}
    }
}

@Composable
fun SellerSignupBottomAppBar(
    onNextButtonClick: () -> Unit,
) {
    Button(
        onClick = { onNextButtonClick() },
        shape = shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text("Buat Profil Penjual")
    }
}
