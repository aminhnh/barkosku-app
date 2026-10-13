package com.barkosku.app.screen

import android.content.res.Configuration
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.barkosku.app.R
import com.barkosku.app.data.RegionRepository
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDisplayLabel
import com.barkosku.app.model.ChatRepository
import com.barkosku.app.model.ItemCondition
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.SellerProfile
import com.barkosku.app.model.SellerStatsRepository
import com.barkosku.app.model.UsedItem
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.Shapes
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun SellerProfileScreen(
    sellerId: String,
    onNavigateBack: () -> Unit,
    onDaftarkanIklan: () -> Unit = {},
    onItemClick: (String) -> Unit = {},
    onNavigateToChat: (String) -> Unit = {},
) {
    var isLoading by remember { mutableStateOf(true) }
    var sellerProfile by remember { mutableStateOf<SellerProfile?>(null) }
    var cityName by remember { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var soldCount by remember { mutableStateOf(0) }
    var avgRating by remember { mutableStateOf<Double?>(null) }
    var reviewCount by remember { mutableStateOf(0) }
    var isStartingChat by remember { mutableStateOf(false) }
    val followedSellerIds by ItemRepository.followedSellerIds.collectAsState()
    val isFollowing = sellerId in followedSellerIds
    val currentUserId = remember { supabase.auth.currentUserOrNull()?.id }
    val isOwnProfile = sellerId == currentUserId
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var searchText by remember { mutableStateOf("") }
    var committedSearchText by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var conditionFilters by remember { mutableStateOf<Set<ItemCondition>>(emptySet()) }
    var sortOption by remember { mutableStateOf(SellerSortOption.TERBARU) }

    val displayedItems = items
        .filter { it.name.contains(committedSearchText, ignoreCase = true) }
        .filter { conditionFilters.isEmpty() || it.condition in conditionFilters }
        .let { list ->
            when (sortOption) {
                SellerSortOption.TERBARU -> list
                SellerSortOption.TERMURAH -> list.sortedBy { it.priceValue }
                SellerSortOption.TERMAHAL -> list.sortedByDescending { it.priceValue }
            }
        }

    LaunchedEffect(sellerId) {
        isLoading = true
        sellerProfile = ItemRepository.getSellerProfile(sellerId)
        cityName = sellerProfile?.kelurahanDesaId?.let { RegionRepository.getCityName(it) }
        items = ItemRepository.getItemsBySeller(sellerId, limit = 50)
        val publicStats = SellerStatsRepository.getPublicStats(sellerId)
        soldCount = publicStats.soldCount
        avgRating = publicStats.avgRating
        reviewCount = publicStats.reviewCount
        ItemRepository.refreshFollowedSellers()
        isLoading = false
    }

    fun startChat() {
        if (isStartingChat) return
        isStartingChat = true
        scope.launch {
            val conversation = ChatRepository.getOrCreateConversation(itemId = null, sellerId = sellerId)
            isStartingChat = false
            conversation?.let { onNavigateToChat(it.id) }
        }
    }

    Scaffold(
        topBar = {
            SellerProfileTopBar(
                onNavigateBack = onNavigateBack,
                searchText = searchText,
                onSearchTextChange = { searchText = it },
                onSearch = { committedSearchText = it },
                onShareClick = {
                    val shopName = sellerProfile?.shopName ?: "toko ini"
                    val shareText = "Lihat $shopName di Barkosku!"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, null))
                },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SellerBannerImage(
                        bannerUrl = sellerProfile?.bannerUrl,
                        modifier = Modifier
                            .height(150.dp)
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 18.dp)
                            .clip(Shapes.medium)
                    )
                }
            }

            item {
                SellerInfoSection(
                    shopName = sellerProfile?.shopName ?: "Toko",
                    logoUrl = sellerProfile?.logoUrl,
                    isVerified = sellerProfile?.isVerified ?: false,
                    cityName = cityName,
                )
                if (!isOwnProfile) {
                    SellerActionsRow(
                        isFollowing = isFollowing,
                        isStartingChat = isStartingChat,
                        onPesanClick = { startChat() },
                        onMengikutiClick = { ItemRepository.toggleFollowSeller(sellerId) },
                    )
                }
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                SellerStatsRow(soldCount = soldCount, avgRating = avgRating, reviewCount = reviewCount)
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                SellerFilterSortRow(
                    isFilterActive = conditionFilters.isNotEmpty(),
                    isSortActive = sortOption != SellerSortOption.TERBARU,
                    onFilterClick = { showFilterSheet = true },
                    onSortClick = { showSortSheet = true },
                )
            }

            if (items.isEmpty()) {
                item { EmptyStoreContent(isOwnProfile = isOwnProfile, onDaftarkanIklan = onDaftarkanIklan) }
            } else if (displayedItems.isEmpty()) {
                item {
                    Text(
                        text = "Tidak ada produk yang cocok dengan pencarian/filter ini.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 24.dp)
                    )
                }
            } else {
                val chunkedItems = displayedItems.chunked(2)
                items(chunkedItems) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .padding(start = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            ItemCard(pair[0], onClick = { pair[0].id?.let(onItemClick) })
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            if (pair.size > 1) {
                                ItemCard(pair[1], onClick = { pair[1].id?.let(onItemClick) })
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showFilterSheet) {
        SellerFilterBottomSheet(
            selectedConditions = conditionFilters,
            onApply = {
                conditionFilters = it
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    if (showSortSheet) {
        SellerSortBottomSheet(
            selectedSort = sortOption,
            onSortSelected = {
                sortOption = it
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }
}

private enum class SellerSortOption(val label: String) {
    TERBARU("Terbaru"),
    TERMURAH("Harga Termurah"),
    TERMAHAL("Harga Termahal"),
}

@Composable
private fun SellerProfileTopBar(
    onNavigateBack: () -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onShareClick: () -> Unit,
) {
    TopAppBar(
        title = {
            StatefulSearchBar(
                searchText = searchText,
                onSearchTextChange = onSearchTextChange,
                onSearch = onSearch,
                placeholder = "Cari di toko ini",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            )
        },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Kembali")
            }
        },
        actions = {
            IconButton(onClick = onShareClick) {
                Icon(
                    painter = painterResource(R.drawable.share),
                    contentDescription = "Bagikan",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
    )
}

@Composable
private fun SellerInfoSection(
    shopName: String,
    logoUrl: String?,
    isVerified: Boolean,
    cityName: String?,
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
                Text(text = shopName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (isVerified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(BluePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Terverifikasi",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            if (isVerified) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Terverifikasi ✓",
                    fontSize = 12.sp,
                    color = BluePrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(0.35f))
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            if (cityName != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Lokasi",
                        tint = BluePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(text = cityName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SellerActionsRow(
    isFollowing: Boolean,
    isStartingChat: Boolean,
    onPesanClick: () -> Unit,
    onMengikutiClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp)
    ) {
        OutlinedButton(
            onClick = onPesanClick,
            enabled = !isStartingChat,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BluePrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary)
        ) {
            Text(if (isStartingChat) "Membuka..." else "Pesan", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onMengikutiClick,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
        ) {
            Text(if (isFollowing) "Mengikuti" else "Ikuti", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SellerStatsRow(soldCount: Int, avgRating: Double?, reviewCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (avgRating != null) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = avgRating?.toString() ?: "-",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Text(
                text = if (reviewCount > 0) "Rating & Ulasan ($reviewCount)" else "Rating & Ulasan",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(36.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Receipt,
                    contentDescription = null,
                    tint = BluePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "$soldCount", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text(text = "Total Transaksi", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SellerFilterSortRow(
    isFilterActive: Boolean = false,
    isSortActive: Boolean = false,
    onFilterClick: () -> Unit = {},
    onSortClick: () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .padding(bottom = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (isFilterActive) BluePrimary else MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .height(35.dp)
                .clickable(onClick = onFilterClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.filter),
                    contentDescription = "Filter",
                    tint = if (isFilterActive) BluePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Filter",
                    color = if (isFilterActive) BluePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, if (isSortActive) BluePrimary else MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .height(35.dp)
                .clickable(onClick = onSortClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Sort,
                    contentDescription = "Urutkan",
                    tint = if (isSortActive) BluePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Urutkan",
                    color = if (isSortActive) BluePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SellerFilterBottomSheet(
    selectedConditions: Set<ItemCondition>,
    onApply: (Set<ItemCondition>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var conditions by remember { mutableStateOf(selectedConditions) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 12.dp, end = 20.dp)
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Filter",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Text(
            text = "Kondisi",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            ItemCondition.entries.forEach { c ->
                val sel = c in conditions
                SellerSelectableChip(c.toDisplayLabel(), sel) {
                    conditions = if (sel) conditions - c else conditions + c
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { onApply(conditions) },
            colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(40.dp)
        ) {
            Text(
                "Terapkan Filter",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SellerSortBottomSheet(
    selectedSort: SellerSortOption,
    onSortSelected: (SellerSortOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 12.dp, end = 20.dp)
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Urutkan",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        SellerSortOption.entries.forEachIndexed { index, option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clickable { onSortSelected(option) }
                    .padding(start = 20.dp, end = 8.dp)
            ) {
                Text(
                    text = option.label,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                RadioButton(
                    selected = selectedSort == option,
                    onClick = { onSortSelected(option) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = BluePrimary,
                        unselectedColor = MaterialTheme.colorScheme.outline,
                    )
                )
            }
            if (index < SellerSortOption.entries.lastIndex) {
                Divider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SellerSelectableChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, if (selected) Color(0xFF9CD7F8) else MaterialTheme.colorScheme.outline),
        color = if (selected) Color(0xFFE6FAFF) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .height(35.dp)
            .clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = if (selected) Color(0xFF2099BA) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun EmptyStoreContent(isOwnProfile: Boolean, onDaftarkanIklan: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.illustration_profil_penjual_kosong),
            contentDescription = null,
            modifier = Modifier.size(200.dp)
        )

        Text(
            text = if (isOwnProfile) "Oops, Etalasemu Masih Kosong" else "Oops, Etalase Ini Masih Kosong",
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isOwnProfile) {
                "Segera buat iklan pertamamu untuk mulai berjualan."
            } else {
                "Penjual ini belum memiliki produk aktif."
            },
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (isOwnProfile) {
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onDaftarkanIklan,
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(text = "Daftarkan Iklan", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun SellerProfileScreenPreview() {
    BarkoskuTheme {
        SellerProfileScreen(sellerId = "", onNavigateBack = {})
    }
}
