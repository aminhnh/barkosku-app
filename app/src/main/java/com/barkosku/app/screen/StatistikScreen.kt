package com.barkosku.app.screen

import android.content.res.Configuration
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.todayFullDateLabel
import com.barkosku.app.model.DateRangePreset
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.SellerStatistikSummary
import com.barkosku.app.model.SellerStatsRepository
import com.barkosku.app.model.TrendPoint
import com.barkosku.app.model.UsedItem
import com.barkosku.app.model.toBounds
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import kotlinx.coroutines.launch

private fun DateRangePreset.headerLabel(): String = when (this) {
    DateRangePreset.HARI_INI -> "Data hari ini  (${todayFullDateLabel()})"
    DateRangePreset.MINGGU_INI -> "Data minggu ini"
    DateRangePreset.BULAN_INI -> "Data bulan ini"
    DateRangePreset.SEMUA -> "Semua data"
}

private fun DateRangePreset.chartCaption(): String = when (this) {
    DateRangePreset.HARI_INI -> "Per 4 Jam, Hari Ini"
    DateRangePreset.MINGGU_INI -> "Senin - Hari Ini"
    DateRangePreset.BULAN_INI -> "Tanggal 1 - Hari Ini"
    DateRangePreset.SEMUA -> "12 Bulan Terakhir"
}

private fun DateRangePreset.descriptionSuffix(): String = when (this) {
    DateRangePreset.HARI_INI -> "hari ini"
    DateRangePreset.MINGGU_INI -> "minggu ini"
    DateRangePreset.BULAN_INI -> "bulan ini"
    DateRangePreset.SEMUA -> "sepanjang waktu"
}

@Composable
fun StatistikScreen(onNavigateBack: () -> Unit, onNavigateToDaftarIklan: () -> Unit = {}) {
    var selectedPreset by remember { mutableStateOf(DateRangePreset.HARI_INI) }
    var summary by remember { mutableStateOf(SellerStatistikSummary()) }
    var salesTrend by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var viewsTrend by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var visitorsTrend by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var recentSoldItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var showRangeSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedPreset) {
        val (rangeStart, rangeEnd) = selectedPreset.toBounds()
        summary = SellerStatsRepository.getStatistikSummary(rangeStart, rangeEnd)
        recentSoldItems = ItemRepository.getRecentSoldItems(rangeStart, rangeEnd)
        salesTrend = SellerStatsRepository.getSalesTrend(selectedPreset)
        viewsTrend = SellerStatsRepository.getViewsTrend(selectedPreset)
        visitorsTrend = SellerStatsRepository.getVisitorsTrend(selectedPreset)
    }

    fun closeRangeSheet(onHidden: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            showRangeSheet = false
            onHidden()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Statistik",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showRangeSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Pilih Rentang Tanggal"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = selectedPreset.headerLabel(),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            StatChartSection(
                label = "Total Penjualan",
                value = formatRupiah(summary.soldRevenue),
                description = "${summary.soldCount} Transaksi berhasil",
                trend = salesTrend,
                caption = selectedPreset.chartCaption(),
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            StatChartSection(
                label = "Produk Dilihat",
                value = "${summary.viewCount} kali",
                description = "Dilihat ${selectedPreset.descriptionSuffix()}",
                trend = viewsTrend,
                caption = selectedPreset.chartCaption(),
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            StatChartSection(
                label = "Total Pengunjung",
                value = "${summary.uniqueVisitorCount} akun",
                description = "Pengunjung ${selectedPreset.descriptionSuffix()}",
                trend = visitorsTrend,
                caption = selectedPreset.chartCaption(),
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            IklanTerjualSection(recentSoldItems, onNavigateToDaftarIklan)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showRangeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRangeSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DateRangeBottomSheet(
                selected = selectedPreset,
                onSelect = { preset ->
                    selectedPreset = preset
                    closeRangeSheet()
                },
                onDismiss = { closeRangeSheet() }
            )
        }
    }
}

@Composable
private fun DateRangeBottomSheet(
    selected: DateRangePreset,
    onSelect: (DateRangePreset) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
        ) {
            Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup")
        }

        DateRangePreset.entries.forEach { preset ->
            DateRangeOptionItem(
                preset = preset,
                selected = preset == selected,
                onClick = { onSelect(preset) },
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun DateRangeOptionItem(preset: DateRangePreset, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Text(
            text = preset.label,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) BluePrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = BluePrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun StatChartSection(
    label: String,
    value: String,
    description: String,
    trend: List<TrendPoint>,
    caption: String,
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrapezoidSectionIndicator()
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 28.sp)
        Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))
        DailyTrendChart(
            dataPoints = trend.map { it.value },
            xLabels = trend.map { it.label },
            caption = caption,
        )
    }
}

@Composable
private fun IklanTerjualSection(items: List<UsedItem>, onNavigateToDaftarIklan: () -> Unit = {}) {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                TrapezoidSectionIndicator(heightDp = 24)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Iklan Terjual", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text(
                text = "Daftar Iklan →",
                color = BluePrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onNavigateToDaftarIklan() }
            )
        }

        if (items.isEmpty()) {
            Text(
                text = "Belum ada iklan yang terjual pada rentang ini",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items.take(2).forEach { item ->
                    SoldItemCard(item = item, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SoldItemCard(item: UsedItem, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
        ) {
            ItemPhotoImage(
                photoUrl = item.photoUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
            )
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .width(113.dp)
                    .background(RedTertiary, shape = RoundedCornerShape(0.dp, 4.dp, 0.dp, 0.dp))
                    .align(Alignment.BottomStart)
            )
            Text(
                text = "Terjual",
                fontSize = 14.sp,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.city,
            fontSize = 11.sp,
            color = BluePrimary,
            maxLines = 1
        )
        Text(
            text = item.name,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 2.dp)
        )
        Text(
            text = item.price,
            fontSize = 12.sp,
            color = RedTertiary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun StatistikScreenPreview() {
    BarkoskuTheme {
        StatistikScreen(onNavigateBack = {})
    }
}
