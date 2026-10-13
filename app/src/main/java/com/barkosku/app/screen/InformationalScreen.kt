package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.barkosku.app.BuildConfig
import com.barkosku.app.R
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary

@Composable
private fun InformationalScaffold(
    titleRes: Int,
    onNavigateBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = titleRes,
                authTopAppBarType = AuthTopAppBarType.PageTitle,
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            content = content
        )
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        Text(
            text = question,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = answer,
            fontSize = 13.sp,
            color = Color(0xFF767676)
        )
    }
}

@Composable
fun PusatBantuanScreen(onNavigateBack: () -> Unit) {
    InformationalScaffold(
        titleRes = BarkoskuScreen.PusatBantuan.title,
        onNavigateBack = onNavigateBack
    ) {
        Text(
            text = "Pertanyaan yang Sering Diajukan",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        FaqItem(
            question = "Bagaimana cara menjual barang di BarkosKu?",
            answer = "Buka tab \"Jual\" di navigasi bawah, lengkapi foto dan detail produkmu, lalu terbitkan iklan. Iklan yang sudah diterbitkan bisa dikelola lewat IklanKu > Daftar Iklan."
        )
        FaqItem(
            question = "Bagaimana cara menghubungi penjual?",
            answer = "Buka halaman detail produk, lalu ketuk tombol \"Chat Penjual\" untuk mulai mengobrol langsung dengan penjualnya."
        )
        FaqItem(
            question = "Apakah pembayaran dilakukan lewat aplikasi?",
            answer = "Saat ini BarkosKu hanya mempertemukan pembeli dan penjual. Kesepakatan harga dan proses pembayaran dilakukan langsung antara kedua pihak di luar aplikasi, jadi selalu pastikan bertransaksi dengan hati-hati."
        )
        FaqItem(
            question = "Bagaimana cara mengedit atau menghapus iklan?",
            answer = "Buka IklanKu > Daftar Iklan, pilih iklan yang ingin diubah, lalu ketuk ikon titik tiga untuk melihat pilihan ubah atau hapus."
        )
        FaqItem(
            question = "Bagaimana cara mengubah informasi tokoku?",
            answer = "Buka IklanKu > Lainnya > Ubah Informasi Penjual untuk mengubah nama toko, foto profil, dan foto banner tokomu."
        )
        FaqItem(
            question = "Bagaimana jika aku menemukan pengguna yang mencurigakan?",
            answer = "Segera hubungi tim kami lewat halaman Hubungi Kami agar bisa kami tindak lanjuti."
        )
    }
}

@Composable
private fun ContactRow(icon: @Composable () -> Unit, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
    ) {
        icon()
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, fontSize = 12.sp, color = Color(0xFF767676))
            Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun HubungiKamiScreen(onNavigateBack: () -> Unit) {
    InformationalScaffold(
        titleRes = BarkoskuScreen.HubungiKami.title,
        onNavigateBack = onNavigateBack
    ) {
        Text(
            text = "Ada pertanyaan atau butuh bantuan? Tim BarkosKu siap membantu lewat kanal berikut.",
            fontSize = 13.sp,
            color = Color(0xFF767676),
            modifier = Modifier.padding(bottom = 24.dp)
        )
        ContactRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Email",
            value = "***@***.**"
        )
        ContactRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "WhatsApp",
            value = "+62 ***-****-****"
        )
        ContactRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Instagram",
            value = "@********"
        )
        ContactRow(
            icon = {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(22.dp)
                )
            },
            label = "Jam Operasional",
            value = "Senin - Sabtu, 08.00 - 16.00 WIB"
        )
    }
}

@Composable
fun TentangBarkoskuScreen(onNavigateBack: () -> Unit) {
    InformationalScaffold(
        titleRes = BarkoskuScreen.TentangBarkosku.title,
        onNavigateBack = onNavigateBack
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 0.dp)
                .padding(bottom = 24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.width(160.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Versi ${BuildConfig.VERSION_NAME}",
                fontSize = 12.sp,
                color = Color(0xFF767676)
            )
        }
        Text(
            text = "BarkosKu adalah marketplace jual-beli barang bekas yang mempertemukan penjual dan pembeli di sekitarmu. Temukan barang berkualitas dengan harga bersahabat, atau jual barangmu yang sudah tidak terpakai dengan mudah dan cepat.",
            fontSize = 13.sp,
            color = Color(0xFF767676),
            modifier = Modifier.padding(bottom = 20.dp)
        )
        Text(
            text = "Misi Kami",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "Mendorong gaya hidup yang lebih berkelanjutan dengan memperpanjang usia pakai barang, sekaligus membantu setiap orang mendapatkan nilai lebih dari barang yang sudah tidak mereka gunakan.",
            fontSize = 13.sp,
            color = Color(0xFF767676)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun PusatBantuanScreenPreview() {
    BarkoskuTheme {
        PusatBantuanScreen(onNavigateBack = {})
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun HubungiKamiScreenPreview() {
    BarkoskuTheme {
        HubungiKamiScreen(onNavigateBack = {})
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun TentangBarkoskuScreenPreview() {
    BarkoskuTheme {
        TentangBarkoskuScreen(onNavigateBack = {})
    }
}
