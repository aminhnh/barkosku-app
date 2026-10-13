package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.barkosku.app.R
import com.barkosku.app.data.RegionRepository
import com.barkosku.app.data.isoTimestampToMonthYear
import com.barkosku.app.data.supabase
import com.barkosku.app.model.Profile
import com.barkosku.app.model.SellerProfile
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import com.barkosku.app.ui.theme.Shapes
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from

private val TipsBannerBackground = Color(0xFF4C3DFF)

@Composable
fun AccountScreen(
    innerPadding: PaddingValues,
    onNavigateToFavorite: () -> Unit = {},
    onNavigateToUbahProfil: () -> Unit = {},
    onNavigateToUlasan: () -> Unit = {},
    onNavigateToPusatBantuan: () -> Unit = {},
    onNavigateToHubungiKami: () -> Unit = {},
    onNavigateToTentangBarkosku: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    var showSignOutDialog by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<Profile?>(null) }
    var sellerProfile by remember { mutableStateOf<SellerProfile?>(null) }
    var cityName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return@LaunchedEffect
        profile = supabase.from("profiles").select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<Profile>()
        if (profile?.isSeller == true) {
            sellerProfile = supabase.from("seller_profiles").select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<SellerProfile>()
            cityName = sellerProfile?.kelurahanDesaId?.let { RegionRepository.getCityName(it) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(bottom = innerPadding.calculateBottomPadding())
            .verticalScroll(rememberScrollState())
    ) {
        AccountTopBar()
        ProfileCard(
            displayName = profile?.fullName ?: "Pengguna",
            photoUrl = profile?.photoUrl,
            locationText = cityName,
            joinedText = profile?.createdAt?.let { isoTimestampToMonthYear(it) },
            onNavigateToUbahProfil = onNavigateToUbahProfil
        )
        Spacer(modifier = Modifier.height(16.dp))
        TipsBanner()
        Spacer(modifier = Modifier.height(20.dp))
        AktivitasCard(onNavigateToFavorite, onNavigateToUlasan)
        Spacer(modifier = Modifier.height(16.dp))
        LainnyaCard(
            onNavigateToPusatBantuan = onNavigateToPusatBantuan,
            onNavigateToHubungiKami = onNavigateToHubungiKami,
            onNavigateToTentangBarkosku = onNavigateToTentangBarkosku,
        )
        Spacer(modifier = Modifier.height(20.dp))
        SignOutButton(onClick = { showSignOutDialog = true })
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showSignOutDialog) {
        SignOutDialog(
            onDismiss = { showSignOutDialog = false },
            onSignOut = {
                showSignOutDialog = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun AccountTopBar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(BluePrimary)
    ) {
        Image(
            painter = painterResource(R.drawable.topbar_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Text(
            text = stringResource(R.string.page_title_my_account),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        )
    }
}

@Composable
private fun ProfileCard(
    displayName: String,
    photoUrl: String?,
    locationText: String?,
    joinedText: String?,
    onNavigateToUbahProfil: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp)
            .clip(Shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        SellerLogoImage(
            logoUrl = photoUrl,
            contentDescription = "Foto Profil",
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Profil",
                    tint = BluePrimary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onNavigateToUbahProfil)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (locationText != null) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Lokasi",
                        tint = BluePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(text = locationText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = "  |  ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Bergabung Sejak",
                    tint = BluePrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(text = joinedText ?: "-", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TipsBanner() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(Shapes.medium)
            .background(TipsBannerBackground)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(20.dp, 2.dp,0.dp, 2.dp)
        ) {
            Text(
                text = "Tips berjualan aman\ndi BarkosKU!",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Nikmati berbelanja barang bekas kos terbaik sesuai keinginanmu!",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        Image(
            painter = painterResource(R.drawable.cash_on_delivery_payment),
            contentDescription = null,
            modifier = Modifier.padding(end = 10.dp).size(100.dp)
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        TrapezoidSectionIndicator()
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun AccountListRow(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        icon()
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun AktivitasCard(onNavigateToFavorite: () -> Unit, onNavigateToUlasan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(Shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        SectionHeader(title = "Aktivitas")
        AccountListRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Favorit Saya",
            onClick = onNavigateToFavorite
        )
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        AccountListRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Ulasan Produk",
            onClick = onNavigateToUlasan
        )
    }
}

@Composable
private fun LainnyaCard(
    onNavigateToPusatBantuan: () -> Unit = {},
    onNavigateToHubungiKami: () -> Unit = {},
    onNavigateToTentangBarkosku: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(Shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        SectionHeader(title = "Lainnya")
        AccountListRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Pusat Bantuan",
            onClick = onNavigateToPusatBantuan
        )
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        AccountListRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Headset,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Hubungi Kami",
            onClick = onNavigateToHubungiKami
        )
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        AccountListRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Tentang BarkosKu",
            onClick = onNavigateToTentangBarkosku
        )
    }
}

@Composable
private fun SignOutButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = Shapes.extraLarge,
        border = BorderStroke(1.dp, BluePrimary),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(48.dp)
    ) {
        Text(
            text = "Sign Out",
            color = BluePrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun SignOutDialog(
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = Shapes.large,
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
                    Image(
                        painter = painterResource(R.drawable.signout),
                        contentDescription = null,
                        modifier = Modifier.width(180.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Yakin mau keluar?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Kamu harus login kembali jika telah keluar dari aplikasi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = "Ya, keluar", fontWeight = FontWeight.SemiBold)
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
fun AccountScreen2() {
    BarkoskuTheme {
        AccountScreen(PaddingValues(0.dp))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun AccountScreenPreview() {
    AccountScreen2()
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SignOutDialogPreview() {
    BarkoskuTheme {
        SignOutDialog(
            onDismiss = {},
            onSignOut = {}
        )
    }
}
