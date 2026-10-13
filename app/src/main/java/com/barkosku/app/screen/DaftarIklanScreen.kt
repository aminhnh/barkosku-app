package com.barkosku.app.screen

import android.content.res.Configuration
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.barkosku.app.R
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDisplayLabel
import com.barkosku.app.model.ItemCondition
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.UsedItem
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.Shapes
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DaftarIklanScreen(
    onNavigateBack: () -> Unit,
    onItemClick: (String) -> Unit = {},
    onEditClick: (String) -> Unit = {},
    onNavigateToFavourite: () -> Unit = {},
    editedItemId: String? = null,
    onEditedItemConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var showBottomSheet by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<UsedItem?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showTandaiTerjualDialog by remember { mutableStateOf(false) }
    var myItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    var committedSearchText by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf(AdStatusFilter.SEMUA) }
    var conditionFilters by remember { mutableStateOf<Set<ItemCondition>>(emptySet()) }
    var sortOption by remember { mutableStateOf(MyAdsSortOption.TERBARU) }

    val displayedItems = myItems
        .filter { it.name.contains(committedSearchText, ignoreCase = true) }
        .filter {
            when (statusFilter) {
                AdStatusFilter.SEMUA -> true
                AdStatusFilter.TERSEDIA -> !it.isSold
                AdStatusFilter.TERJUAL -> it.isSold
            }
        }
        .filter { conditionFilters.isEmpty() || it.condition in conditionFilters }
        .let { list ->
            when (sortOption) {
                MyAdsSortOption.TERBARU -> list
                MyAdsSortOption.TERMURAH -> list.sortedBy { it.priceValue }
                MyAdsSortOption.STOK_TERBANYAK -> list.sortedByDescending { it.stock }
                MyAdsSortOption.DILIHAT_TERBANYAK -> list.sortedByDescending { it.viewCount }
            }
        }

    LaunchedEffect(Unit) {
        val sellerId = supabase.auth.currentUserOrNull()?.id ?: return@LaunchedEffect
        myItems = ItemRepository.getMyItems(sellerId)
    }

    LaunchedEffect(editedItemId) {
        if (editedItemId != null) {
            val sellerId = supabase.auth.currentUserOrNull()?.id
            if (sellerId != null) {
                myItems = ItemRepository.getMyItems(sellerId)
            }
            successMessage = "Iklan berhasil diperbarui"
            onEditedItemConsumed()
        }
    }

    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            delay(2500)
            successMessage = null
        }
    }

    fun closeBottomSheet(onHidden: () -> Unit = {}) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            showBottomSheet = false
            onHidden()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                DaftarIklanTopBar(
                    onNavigateBack = onNavigateBack,
                    searchText = searchText,
                    onSearchTextChange = { searchText = it },
                    onSearch = { committedSearchText = it },
                    onFavoriteClick = onNavigateToFavourite,
                    onShareClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Lihat semua iklan saya di Barkosku!")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                item {
                    Text(
                        text = "Daftar Iklan",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                    )
                }

                item {
                    FilterSortRow(
                        isFilterActive = statusFilter != AdStatusFilter.SEMUA || conditionFilters.isNotEmpty(),
                        isSortActive = sortOption != MyAdsSortOption.TERBARU,
                        onFilterClick = { showFilterSheet = true },
                        onSortClick = { showSortSheet = true },
                    )
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                if (displayedItems.isEmpty()) {
                    item {
                        Text(
                            text = if (myItems.isEmpty()) {
                                "Belum ada iklan"
                            } else {
                                "Tidak ada iklan yang cocok dengan pencarian/filter"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                        )
                    }
                } else {
                    items(displayedItems) { item ->
                        AdListItem(
                            item,
                            onClick = { item.id?.let(onItemClick) },
                            onThreeDotsClick = {
                                selectedItem = item
                                showBottomSheet = true
                            },
                        )
                        Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        if (successMessage != null) {
            SuccessToast(
                message = successMessage.orEmpty(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AdOptionsBottomSheet(
                onDismiss = { closeBottomSheet() },
                onMengubahIklan = {
                    val itemId = selectedItem?.id
                    closeBottomSheet { itemId?.let(onEditClick) }
                },
                onHapusIklan = { closeBottomSheet { showDeleteDialog = true } },
                onTandaiTerjual = { closeBottomSheet { showTandaiTerjualDialog = true } },
                showMengubahIklan = selectedItem?.isSold == false,
                showTandaiTerjual = selectedItem?.isSold == false,
            )
        }
    }

    if (showDeleteDialog) {
        val item = selectedItem
        HapusIklanDialog(
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                val itemId = item?.id ?: return@HapusIklanDialog
                scope.launch {
                    ItemRepository.deleteItem(itemId)
                    myItems = myItems.filterNot { it.id == itemId }
                    successMessage = "Iklan berhasil dihapus"
                }
            }
        )
    }

    if (showTandaiTerjualDialog) {
        val item = selectedItem
        TandaiTerjualDialog(
            onDismiss = { showTandaiTerjualDialog = false },
            onConfirm = {
                showTandaiTerjualDialog = false
                val itemId = item?.id ?: return@TandaiTerjualDialog
                scope.launch {
                    ItemRepository.markItemAsSold(itemId)
                    myItems = myItems.map { if (it.id == itemId) it.copy(isSold = true) else it }
                    successMessage = "Iklan berhasil ditandai terjual"
                }
            }
        )
    }

    if (showFilterSheet) {
        MyAdsFilterBottomSheet(
            selectedStatus = statusFilter,
            selectedConditions = conditionFilters,
            onApply = { status, conditions ->
                statusFilter = status
                conditionFilters = conditions
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    if (showSortSheet) {
        MyAdsSortBottomSheet(
            selectedSort = sortOption,
            onSortSelected = {
                sortOption = it
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }
}

private enum class AdStatusFilter(val label: String) {
    SEMUA("Semua"),
    TERSEDIA("Tersedia"),
    TERJUAL("Terjual"),
}

private enum class MyAdsSortOption(val label: String) {
    TERBARU("Terbaru"),
    TERMURAH("Harga Termurah"),
    STOK_TERBANYAK("Stok Terbanyak"),
    DILIHAT_TERBANYAK("Paling Banyak Dilihat"),
}

@Composable
private fun DaftarIklanTopBar(
    onNavigateBack: () -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onSearch: (String) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
) {
    TopAppBar(
        title = {
            StatefulSearchBar(
                searchText = searchText,
                onSearchTextChange = onSearchTextChange,
                onSearch = onSearch,
                placeholder = "Cari Iklanmu",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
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
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Favorit",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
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
private fun FilterSortRow(
    isFilterActive: Boolean = false,
    isSortActive: Boolean = false,
    onFilterClick: () -> Unit = {},
    onSortClick: () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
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
                    modifier = Modifier
                        .size(16.dp)
                        .padding(end = 0.dp)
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
private fun MyAdsFilterBottomSheet(
    selectedStatus: AdStatusFilter,
    selectedConditions: Set<ItemCondition>,
    onApply: (AdStatusFilter, Set<ItemCondition>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember { mutableStateOf(selectedStatus) }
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
            text = "Status",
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
            AdStatusFilter.entries.forEach { option ->
                SelectableChip(option.label, status == option) { status = option }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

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
                SelectableChip(c.toDisplayLabel(), sel) {
                    conditions = if (sel) conditions - c else conditions + c
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { onApply(status, conditions) },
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
private fun MyAdsSortBottomSheet(
    selectedSort: MyAdsSortOption,
    onSortSelected: (MyAdsSortOption) -> Unit,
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

        MyAdsSortOption.entries.forEachIndexed { index, option ->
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
                        selectedColor = Color(0xFF0D75FF),
                        unselectedColor = MaterialTheme.colorScheme.outline,
                    )
                )
            }
            if (index < MyAdsSortOption.entries.lastIndex) {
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
private fun SelectableChip(text: String, selected: Boolean, onClick: () -> Unit) {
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
private fun AdOptionsBottomSheet(
    onDismiss: () -> Unit,
    onMengubahIklan: () -> Unit = onDismiss,
    onHapusIklan: () -> Unit = onDismiss,
    onTandaiTerjual: () -> Unit = onDismiss,
    showMengubahIklan: Boolean = true,
    showTandaiTerjual: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Tutup"
            )
        }

        if (showMengubahIklan) {
            AdOptionsItem(label = "Mengubah Iklan", onClick = onMengubahIklan)
        }
        AdOptionsItem(label = "Hapus Iklan", onClick = onHapusIklan)
        if (showTandaiTerjual) {
            AdOptionsItem(label = "Tandai Terjual", onClick = onTandaiTerjual)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun HapusIklanDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Shapes.large, color = MaterialTheme.colorScheme.surface) {
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Hapus iklan ini?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Iklan yang telah dihapus tidak akan ditampilkan lagi dan tidak dapat dikembalikan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Ya, Hapus", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, BluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Batalkan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TandaiTerjualDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Shapes.large, color = MaterialTheme.colorScheme.surface) {
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Tandai iklan ini sebagai terjual?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Iklan yang ditandai terjual akan disembunyikan dari pembeli lain.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Ya, Tandai Terjual", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, BluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Batalkan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdOptionsItem(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp)
    )
}

@Composable
private fun AdListItem(item: UsedItem, onClick: () -> Unit = {}, onThreeDotsClick: () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Box(modifier = Modifier.size(80.dp)) {
            ItemPhotoImage(
                photoUrl = item.photoUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .alpha(if (item.isSold) 0.4f else 1f)
            )
            if (item.isSold) {
                Surface(
                    color = Color(0xCC000000),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = "TERJUAL",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f).alpha(if (item.isSold) 0.5f else 1f)) {
            Text(
                text = item.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = item.price,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Text(
                text = "Stok: ${item.stock}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdStat(icon = { Icon(Icons.Default.Visibility, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp)) }, value = "${item.viewCount}")
                AdStat(icon = { Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp)) }, value = "${item.favoriteCount}")
                AdStat(icon = { Icon(painter = painterResource(R.drawable.share), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp)) }, value = "${item.shareCount}")
            }
        }

        OutlinedIconButton(
            onClick = onThreeDotsClick,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.three_dots),
                contentDescription = "Opsi",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AdStat(icon: @Composable () -> Unit, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Text(value, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun DaftarIklanScreenPreview() {
    BarkoskuTheme {
        DaftarIklanScreen(onNavigateBack = {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun HapusIklanDialogPreview() {
    BarkoskuTheme {
        HapusIklanDialog(onDismiss = {}, onConfirm = {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun TandaiTerjualDialogPreview() {
    BarkoskuTheme {
        TandaiTerjualDialog(onDismiss = {}, onConfirm = {})
    }
}
