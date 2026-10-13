package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import com.barkosku.app.R
import com.barkosku.app.data.RegionRepository
import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.generateStatisticsPdf
import com.barkosku.app.data.nowAsUpdatedAtLabel
import com.barkosku.app.data.supabase
import com.barkosku.app.model.DateRangePreset
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.SellerAdStats
import com.barkosku.app.model.SellerProfile
import com.barkosku.app.model.SellerStatistikSummary
import com.barkosku.app.model.SellerStatsRepository
import com.barkosku.app.model.TrendPoint
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.Shapes
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlin.math.roundToInt

@Composable
fun MyAdsScreen(
    innerPadding: PaddingValues,
    onNavigateToStatistik: () -> Unit = {},
    onNavigateToDaftarIklan: () -> Unit = {},
    onNavigateToSellerProfile: () -> Unit = {},
    onNavigateToUbahInformasiPenjual: () -> Unit = {},
    sellerInfoUpdated: Boolean? = null,
    onSellerInfoUpdatedConsumed: () -> Unit = {},
) {
    var sellerProfile by remember { mutableStateOf<SellerProfile?>(null) }
    var cityName by remember { mutableStateOf<String?>(null) }
    var itemCount by remember { mutableStateOf(0) }
    var adStats by remember { mutableStateOf(SellerAdStats()) }
    var lifetimeSummary by remember { mutableStateOf(SellerStatistikSummary()) }
    var dailySales by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var dailyViews by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var dailyVisitors by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var updatedAtLabel by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return@LaunchedEffect
        sellerProfile = supabase.from("seller_profiles").select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<SellerProfile>()
        cityName = sellerProfile?.kelurahanDesaId?.let { RegionRepository.getCityName(it) }
        itemCount = ItemRepository.countMyItems(userId)
        adStats = SellerStatsRepository.getAdStats()
        lifetimeSummary = SellerStatsRepository.getStatistikSummary(rangeStart = null, rangeEnd = null)
        dailySales = SellerStatsRepository.getSalesTrend(DateRangePreset.SEMUA)
        dailyViews = SellerStatsRepository.getViewsTrend(DateRangePreset.SEMUA)
        dailyVisitors = SellerStatsRepository.getVisitorsTrend(DateRangePreset.SEMUA)
        updatedAtLabel = nowAsUpdatedAtLabel()
    }

    LaunchedEffect(sellerInfoUpdated) {
        if (sellerInfoUpdated == true) {
            val userId = supabase.auth.currentUserOrNull()?.id ?: return@LaunchedEffect
            sellerProfile = supabase.from("seller_profiles").select {
                filter { eq("id", userId) }
            }.decodeSingleOrNull<SellerProfile>()
            onSellerInfoUpdatedConsumed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = innerPadding.calculateBottomPadding())
            .verticalScroll(rememberScrollState())
    ) {
        MyAdsTopBar()
        StoreBanner(bannerUrl = sellerProfile?.bannerUrl)
        StoreProfile(
            shopName = sellerProfile?.shopName ?: "Tokoku",
            logoUrl = sellerProfile?.logoUrl,
            cityName = cityName,
            isVerified = sellerProfile?.isVerified ?: false,
            onNavigateToSellerProfile = onNavigateToSellerProfile,
        )
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        TransaksiSection(adStats)
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        DaftarIklanSection(itemCount, onNavigateToDaftarIklan)
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        StatistikSection(
            soldCount = adStats.soldCount,
            dailySales = dailySales,
            updatedAtLabel = updatedAtLabel,
            onNavigateToStatistik = onNavigateToStatistik,
        )
        Divider(color = MaterialTheme.colorScheme.outlineVariant)
        LainnyaSection(
            onNavigateToUbahInformasiPenjual = onNavigateToUbahInformasiPenjual,
            shopName = sellerProfile?.shopName ?: "Tokoku",
            updatedAtLabel = updatedAtLabel,
            adStats = adStats,
            lifetimeSummary = lifetimeSummary,
            dailySales = dailySales,
            dailyViews = dailyViews,
            dailyVisitors = dailyVisitors,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun MyAdsTopBar() {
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
            text = "IklanKu",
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
private fun StoreBanner(bannerUrl: String? = null) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        SellerBannerImage(
            bannerUrl = bannerUrl,
            modifier = Modifier
                .height(150.dp)
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 18.dp)
                .clip(Shapes.medium)
        )
    }
}

@Composable
private fun StoreProfile(
    shopName: String,
    logoUrl: String?,
    cityName: String?,
    isVerified: Boolean,
    onNavigateToSellerProfile: () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        SellerLogoImage(
            logoUrl = logoUrl,
            contentDescription = "Store Logo",
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = shopName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                if (isVerified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(BluePrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Verified",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            if (cityName != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Location",
                        tint = BluePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = cityName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Lihat Halaman Profilmu >",
                color = BluePrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onNavigateToSellerProfile() }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String = "") {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrapezoidSectionIndicator()
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun TransaksiSection(stats: SellerAdStats) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        SectionHeader(
            title = "Transaksi Iklanmu",
            subtitle = "Riwayat transaksi mengenai iklanmu"
        )
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    number = "${stats.soldCount}",
                    label = "Iklan Terjual",
                    subLabel = "Total Pendapatan",
                    value = "+ ${formatRupiah(stats.soldRevenue)}",
                    showValue = true
                )
                Spacer(modifier = Modifier.width(12.dp))
                StatCard(
                    modifier = Modifier.weight(1f),
                    number = "${stats.activeCount}",
                    label = "Iklan Aktif",
                    subLabel = "Potensi Pendapatan",
                    value = "+ ${formatRupiah(stats.activePotentialRevenue)}",
                    showValue = true
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    number = "${stats.favoritedItemsCount}",
                    label = "Iklan Diminati"
                )
                Spacer(modifier = Modifier.width(12.dp))
                StatCard(
                    modifier = Modifier.weight(1f),
                    number = "${stats.totalViews}",
                    label = "Jumlah Pengunjung"
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    number: String,
    label: String,
    subLabel: String = "",
    value: String = "",
    showValue: Boolean = false
) {
    Column(
        modifier = modifier
            .border(1.dp, BluePrimary, RoundedCornerShape(8.dp))
            .padding(16.dp)
    ) {
        Text(number, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (showValue) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(subLabel, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 12.sp, color = Color(0xFF22A55A), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DaftarIklanSection(itemCount: Int, onNavigateToDaftarIklan: () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            TrapezoidSectionIndicator(heightDp = 34)
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("Daftar Iklan", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("$itemCount Iklan Diposting", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = "Daftar Iklan →",
            color = BluePrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable { onNavigateToDaftarIklan() }
        )
    }
}

@Composable
private fun StatistikSection(
    soldCount: Int,
    dailySales: List<TrendPoint>,
    updatedAtLabel: String,
    onNavigateToStatistik: () -> Unit,
) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        SectionHeader(
            title = "StatistikMu",
            subtitle = if (updatedAtLabel.isNotEmpty()) "Diperbaharui $updatedAtLabel" else ""
        )
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text("Total Penjualan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("$soldCount Transaksi berhasil", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))
            DailyTrendChart(
                dataPoints = dailySales.map { it.value },
                xLabels = dailySales.map { it.label },
                caption = "12 Bulan Terakhir",
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Lihat Selengkapnya",
                color = BluePrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToStatistik() }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun DailyTrendChart(dataPoints: List<Float>, xLabels: List<String>, caption: String) {
    val maxValue = maxOf(5f, dataPoints.maxOrNull() ?: 0f)
    val yLabels = (5 downTo 0).map { step -> (maxValue * step / 5f).roundToInt().toString() }
    val chartColor = BluePrimary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        Column(
            modifier = Modifier
                .width(16.dp)
                .padding(bottom = 20.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            yLabels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val w = size.width
                val h = size.height

                for (i in 0..5) {
                    val y = h * (i.toFloat() / 5f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val stepX = if (dataPoints.size > 1) w / (dataPoints.size - 1).toFloat() else 0f
                val path = Path()
                for (i in dataPoints.indices) {
                    val x = i * stepX
                    val y = h * (1f - dataPoints[i] / maxValue)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = chartColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                for (i in dataPoints.indices) {
                    if (dataPoints[i] > 0f) {
                        val x = i * stepX
                        val y = h * (1f - dataPoints[i] / maxValue)
                        drawCircle(color = chartColor, radius = 4.dp.toPx(), center = Offset(x, y))
                        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(x, y))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                xLabels.forEach { label ->
                    Text(
                        text = label,
                        fontSize = 7.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.dp)
                .background(chartColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(caption, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LainnyaSection(
    onNavigateToUbahInformasiPenjual: () -> Unit = {},
    shopName: String,
    updatedAtLabel: String,
    adStats: SellerAdStats,
    lifetimeSummary: SellerStatistikSummary,
    dailySales: List<TrendPoint>,
    dailyViews: List<TrendPoint>,
    dailyVisitors: List<TrendPoint>,
) {
    val context = LocalContext.current
    Column {
        SectionHeader(title = "Lainnya")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onNavigateToUbahInformasiPenjual)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Ubah Informasi Penjual", fontSize = 14.sp)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    val uri = generateStatisticsPdf(
                        context = context,
                        shopName = shopName,
                        updatedAtLabel = updatedAtLabel,
                        adStats = adStats,
                        lifetimeSummary = lifetimeSummary,
                        dailySales = dailySales,
                        dailyViews = dailyViews,
                        dailyVisitors = dailyVisitors,
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Simpan atau Bagikan Statistik"))
                }
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Unduh Statistik (PDF)", fontSize = 14.sp)
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun MyAdsScreenPreview() {
    BarkoskuTheme {
        MyAdsScreen(PaddingValues(0.dp))
    }
}
