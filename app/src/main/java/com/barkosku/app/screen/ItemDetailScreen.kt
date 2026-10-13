package com.barkosku.app.screen

import android.content.res.Configuration
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.barkosku.app.data.MAX_MONEY_DIGITS
import com.barkosku.app.R
import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.isoTimestampToFullDate
import com.barkosku.app.data.isoTimestampToMonthYear
import com.barkosku.app.data.isoTimestampToRelativeDay
import com.barkosku.app.data.rememberLastKnownLocation
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDisplayLabel
import com.barkosku.app.model.ActivityRepository
import com.barkosku.app.model.ChatRepository
import com.barkosku.app.model.DiscussionMessage
import com.barkosku.app.model.DiscussionRepository
import com.barkosku.app.model.DiscussionThread
import com.barkosku.app.model.ItemDetail
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.UsedItem
import com.barkosku.app.model.toOfferErrorMessage
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ItemDetailScreen(
    itemId: String = "",
    onNavigateBack: () -> Unit,
    onNavigateToDiskusi: () -> Unit = {},
    onNavigateToSemuaDiskusi: () -> Unit = {},
    onNavigateToChat: (String) -> Unit = {},
    onItemClick: (String) -> Unit = {},
    onNavigateToSellerProfile: (String) -> Unit = {},
    onSearchSubmit: (String) -> Unit = {},
) {
    var isLoading by remember { mutableStateOf(true) }
    var item by remember { mutableStateOf<ItemDetail?>(null) }
    var sellerItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var similarItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var latestDiscussion by remember { mutableStateOf<DiscussionThread?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentUserId = remember { supabase.auth.currentUserOrNull()?.id }
    val lastKnownLocation = rememberLastKnownLocation()
    var isStartingChat by remember { mutableStateOf(false) }
    var isSubmittingOffer by remember { mutableStateOf(false) }
    var offerError by remember { mutableStateOf<String?>(null) }

    fun startChat(detail: ItemDetail, onConversationReady: (String) -> Unit) {
        if (isStartingChat) return
        isStartingChat = true
        coroutineScope.launch {
            val conversation = try {
                ChatRepository.getOrCreateConversation(detail.id, detail.sellerId)
            } catch (e: Exception) {
                null
            }
            isStartingChat = false
            conversation?.let { onConversationReady(it.id) }
        }
    }

    LaunchedEffect(itemId) {
        isLoading = true
        val detail = ItemRepository.getItemDetail(itemId)
        item = detail
        isLoading = false
        if (detail != null) {
            if (detail.sellerId != currentUserId) {
                ActivityRepository.logItemView(detail.id)
            }
            detail.photoUrls.forEach { url ->
                context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).build())
            }
            sellerItems = ItemRepository.getItemsBySeller(detail.sellerId, excludeItemId = detail.id)
            similarItems = ItemRepository.getSimilarItems(
                detail, lastKnownLocation?.first, lastKnownLocation?.second
            )
            latestDiscussion = try {
                DiscussionRepository.getDiscussionThreads(detail.id).firstOrNull()
            } catch (e: Exception) {
                null
            }
        }
    }

    var selectedTab by remember { mutableStateOf(0) }
    var showReadMoreSheet by remember { mutableStateOf(false) }
    var showOfferSheet by remember { mutableStateOf(false) }

    if (showOfferSheet && item != null) {
        val offerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOfferSheet = false },
            sheetState = offerSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            OfferBottomSheetContent(
                productPrice = item!!.price,
                maxOffer = item!!.maxOffer,
                isSubmitting = isSubmittingOffer,
                errorMessage = offerError,
                onDismiss = { showOfferSheet = false },
                onCreateOffer = { amount ->
                    val detail = item ?: return@OfferBottomSheetContent
                    if (isSubmittingOffer) return@OfferBottomSheetContent
                    isSubmittingOffer = true
                    offerError = null
                    coroutineScope.launch {
                        try {
                            val conversation = ChatRepository.getOrCreateConversation(detail.id, detail.sellerId)
                                ?: throw IllegalStateException("Sesi tidak ditemukan. Silakan masuk kembali.")
                            ChatRepository.createOffer(conversation.id, detail.id, detail.sellerId, amount)
                            isSubmittingOffer = false
                            showOfferSheet = false
                            onNavigateToChat(conversation.id)
                        } catch (e: Exception) {
                            isSubmittingOffer = false
                            offerError = e.toOfferErrorMessage()
                        }
                    }
                }
            )
        }
    }

    if (showReadMoreSheet && item != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showReadMoreSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ProductInfoBottomSheetContent(
                item = item!!,
                selectedTab = selectedTab,
                isOwnItem = item!!.sellerId == currentUserId,
                onDismiss = { showReadMoreSheet = false },
                onNavigateToDiskusi = onNavigateToDiskusi
            )
        }
    }

    Scaffold(
        topBar = {
            ItemDetailTopBar(
                itemId,
                item,
                onNavigateBack,
                onSearchSubmit,
                canFavourite = item?.let { it.sellerId != currentUserId } == true,
            )
        },
        bottomBar = {
            val currentItem = item
            if (currentItem != null && currentItem.sellerId != currentUserId) {
                Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { startChat(currentItem, onNavigateToChat) },
                            enabled = !isStartingChat,
                            modifier = Modifier.weight(1f),
                            shape = shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Text(if (isStartingChat) "Membuka..." else "Chat Penjual")
                        }
                        Button(
                            onClick = { offerError = null; showOfferSheet = true },
                            modifier = Modifier.weight(1f),
                            shape = shapes.small
                        ) {
                            Text("Buat Tawaran")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val currentItem = item
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            currentItem == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Iklan tidak ditemukan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            else -> LazyColumn(modifier = Modifier.padding(innerPadding)) {
                item {
                    ItemImagePager(
                        photoUrls = currentItem.photoUrls.ifEmpty { listOfNotNull(currentItem.photoUrl) },
                        isSold = currentItem.isSold
                    )
                }
                item {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                        Text(
                            text = formatRupiah(currentItem.price),
                            color = BluePrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = currentItem.title,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.location),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = listOfNotNull(currentItem.cityName, currentItem.provinceName)
                                    .joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            )
                            if (currentItem.createdAt != null) {
                                Text(
                                    text = isoTimestampToFullDate(currentItem.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
                item { Divider() }
                item {
                    TabRow(selectedTabIndex = selectedTab) {
                        listOf("Detail Produk", "Informasi Produk").forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title) }
                            )
                        }
                    }
                }
                item {
                    Column {
                        Box(modifier = Modifier.height(130.dp)) {
                            when (selectedTab) {
                                0 -> ProductDetailTable(currentItem)
                                else -> Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 16.dp)
                                ) {
                                    Text(
                                        text = currentItem.description?.ifBlank { null }
                                            ?: "Penjual belum menambahkan deskripsi.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            val backgroundColor = MaterialTheme.colorScheme.background
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(backgroundColor.copy(alpha = 0f), backgroundColor)
                                        )
                                    )
                            )
                        }
                        Text(
                            text = "Baca Selengkapnya",
                            color = BluePrimary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                                .clickable { showReadMoreSheet = true }
                        )
                    }
                }
                item { Divider() }
                if (currentItem.sellerId != currentUserId || latestDiscussion != null) {
                    item {
                        DiscussionSection(
                            latestDiscussion = latestDiscussion,
                            sellerId = currentItem.sellerId,
                            onNavigateToDiskusi = onNavigateToDiskusi,
                            onNavigateToSemuaDiskusi = onNavigateToSemuaDiskusi,
                        )
                    }
                }
                item { SellerProfileSection(currentItem, onNavigateToSellerProfile) }
                if (sellerItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "Iklan Lainnya Oleh Penjual Ini",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            modifier = Modifier.padding(bottom = 16.dp)
                        ) {
                            items(sellerItems) { relatedItem ->
                                ItemCard(relatedItem, onClick = { relatedItem.id?.let(onItemClick) })
                            }
                        }
                    }
                }
                if (similarItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "Iklan serupa",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp)
                        )
                    }
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            modifier = Modifier.padding(bottom = 36.dp)
                        ) {
                            items(similarItems) { relatedItem ->
                                ItemCard(relatedItem, onClick = { relatedItem.id?.let(onItemClick) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemImagePager(photoUrls: List<String>, isSold: Boolean = false) {
    val pagerState = rememberPagerState(pageCount = { photoUrls.size.coerceAtLeast(1) })
    var showFullscreen by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = photoUrls.size,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val url = photoUrls.getOrNull(page)
            ItemPhotoImage(
                photoUrl = url,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isSold) 0.5f else 1f)
                    .clickable { showFullscreen = true }
            )
        }
        if (photoUrls.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                repeat(photoUrls.size) { index ->
                    val color = if (pagerState.currentPage == index) {
                        Color.White
                    } else {
                        Color.White.copy(alpha = 0.5f)
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
        if (isSold) {
            Surface(
                color = Color(0xCC000000),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = "TERJUAL",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }

    if (showFullscreen) {
        FullscreenImagePager(
            photoUrls = photoUrls,
            initialPage = pagerState.currentPage,
            onDismiss = { showFullscreen = false }
        )
    }
}

@Composable
private fun FullscreenImagePager(
    photoUrls: List<String>,
    initialPage: Int,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { photoUrls.size.coerceAtLeast(1) }
    )
    var offsetY by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val backgroundAlpha = (1f - (kotlin.math.abs(offsetY) / dismissThresholdPx) * 0.6f).coerceIn(0.4f, 1f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backgroundAlpha))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, offsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                offsetY += dragAmount
                            },
                            onDragEnd = {
                                if (kotlin.math.abs(offsetY) > dismissThresholdPx) {
                                    onDismiss()
                                } else {
                                    offsetY = 0f
                                }
                            },
                            onDragCancel = { offsetY = 0f }
                        )
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = photoUrls.size,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val url = photoUrls.getOrNull(page)
                    ItemPhotoImage(
                        photoUrl = url,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Tutup",
                    tint = Color.White
                )
            }
            if (photoUrls.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                ) {
                    repeat(photoUrls.size) { index ->
                        val color = if (pagerState.currentPage == index) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.5f)
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemDetailTopBar(
    itemId: String,
    item: ItemDetail?,
    onNavigateBack: () -> Unit,
    onSearchSubmit: (String) -> Unit,
    canFavourite: Boolean,
) {
    var searchText by remember { mutableStateOf("") }
    val favouriteIds by ItemRepository.favouriteItemIds.collectAsState()
    val isFavourite = itemId in favouriteIds
    val context = LocalContext.current

    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "Kembali"
                )
            }
        },
        title = {
            CustomSearchBar(
                searchText = searchText,
                placeholder = "Cari di Barkosku",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                onSearchTextChange = { searchText = it },
                onSearch = { if (it.isNotBlank()) onSearchSubmit(it) },
            )
        },
        actions = {
            if (canFavourite) {
                IconButton(onClick = { ItemRepository.toggleFavourite(itemId) }) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavourite) "Hapus dari favorit" else "Simpan",
                        tint = if (isFavourite) RedTertiary else LocalContentColor.current
                    )
                }
            }
            IconButton(onClick = {
                val detail = item ?: return@IconButton
                ActivityRepository.logItemShare(detail.id)
                val shareText = "Lihat \"${detail.title}\" seharga ${formatRupiah(detail.price)} di Barkosku!"
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(sendIntent, null))
            }) {
                Icon(
                    painter = painterResource(R.drawable.share),
                    contentDescription = "Bagikan"
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun ProductDetailTable(item: ItemDetail) {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        DetailTableRow("Kondisi", item.condition.toDisplayLabel())
        Divider()
        DetailTableRow("Stok barang", item.stock.toString())
        Divider()
        DetailTableRow("Negosiasi harga", if (item.isNegotiable) "Tersedia" else "Tidak tersedia")
    }
}

@Composable
private fun DetailTableRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun DiscussionSection(
    latestDiscussion: DiscussionThread?,
    sellerId: String,
    onNavigateToDiskusi: () -> Unit,
    onNavigateToSemuaDiskusi: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        if (latestDiscussion == null) {
            Text(
                text = "Diskusi Produk",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp)
            )
            Divider()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(R.drawable.onboarding2),
                    contentDescription = null,
                    modifier = Modifier
                        .size(180.dp)
                        .padding(top = 24.dp)
                )
                Text(
                    text = "Coba diskusi dengan penjual, yuk!",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 24.dp)
                )
                OutlinedButton(
                    onClick = onNavigateToDiskusi,
                    shape = shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                ) {
                    Text("Mulai Diskusi")
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Diskusi Produk",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onNavigateToSemuaDiskusi)
                ) {
                    Text(
                        text = "Lihat Semua",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BluePrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.ArrowForward,
                        contentDescription = null,
                        tint = BluePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Divider()
            DiscussionQuestionPreview(latestDiscussion.question)
            latestDiscussion.replies.forEach { reply ->
                DiscussionReplyItem(
                    reply,
                    isFromSeller = reply.userId == sellerId,
                    modifier = Modifier.padding(start = 48.dp, end = 24.dp, bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
fun DiscussionQuestionPreview(question: DiscussionMessage) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        SellerLogoImage(
            logoUrl = question.authorPhotoUrl,
            contentDescription = null,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = question.authorName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                if (question.createdAt != null) {
                    Text(
                        text = " · ${isoTimestampToRelativeDay(question.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
            Text(
                text = question.content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SellerProfileSection(item: ItemDetail, onNavigateToSellerProfile: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToSellerProfile(item.sellerId) }
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Profil Penjual",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Row(verticalAlignment = Alignment.Top) {
            SellerLogoImage(
                logoUrl = item.sellerLogoUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.width(12.dp))
            Column (
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                Text(
                    text = item.sellerShopName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = BluePrimary
                )
                if (item.sellerJoinedAt != null) {
                    Text(
                        text = "Bergabung sejak ${isoTimestampToMonthYear(item.sellerJoinedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                if (item.sellerIsVerified) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Penjual Terverifikasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(BluePrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Lihat Profil",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BluePrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ProductInfoBottomSheetContent(
    item: ItemDetail,
    selectedTab: Int,
    isOwnItem: Boolean = false,
    onDismiss: () -> Unit,
    onNavigateToDiskusi: () -> Unit = {}
) {
    val title = if (selectedTab == 0) "Detail Produk" else "Informasi Produk"
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Tutup")
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Divider()
        when (selectedTab) {
            0 -> ProductDetailTableFull(item)
            else -> InformasiProdukContent(item)
        }
        if (!isOwnItem) {
            Divider(modifier = Modifier.padding(top = 8.dp))
            BottomSheetDiscussionFooter(onNavigateToDiskusi)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ProductDetailTableFull(item: ItemDetail) {
    Column {
        DetailTableRow("Kondisi", item.condition.toDisplayLabel())
        Divider()
        DetailTableRow("Stok barang", item.stock.toString())
        Divider()
        DetailTableRow("Negosiasi harga", if (item.isNegotiable) "Tersedia" else "Tidak tersedia")
        Divider()
        DetailTableRow("Kategori", item.categoryName ?: "-")
    }
}

@Composable
private fun InformasiProdukContent(item: ItemDetail) {
    Text(
        text = item.description?.ifBlank { null } ?: "Penjual belum menambahkan deskripsi.",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
private fun BottomSheetDiscussionFooter(onNavigateToDiskusi: () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.onboarding2),
            contentDescription = null,
            modifier = Modifier
                .size(160.dp)
                .padding(top = 16.dp)
        )
        Text(
            text = "Ingin bertanya hal lain seputar produk ini?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        OutlinedButton(
            onClick = onNavigateToDiskusi,
            shape = shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Diskusi dengan Penjual",
                color = BluePrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun OfferBottomSheetContent(
    productPrice: Long = 740_000L,
    initialAmount: Long = productPrice,
    maxOffer: Long? = null,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    submitLabel: String = "Buat Penawaran",
    submittingLabel: String = "Mengirim...",
    onDismiss: () -> Unit,
    onCreateOffer: (Long) -> Unit = {}
) {
    val isFixedPrice = maxOffer == null
    var offerDigits by remember(initialAmount) { mutableStateOf(initialAmount.toString()) }
    val offerAmount = if (isFixedPrice) productPrice else offerDigits.toLongOrNull() ?: 0L
    val discount = productPrice - offerAmount
    val minAcceptablePrice = maxOffer?.let { (productPrice - it).coerceAtLeast(0L) }
    val amountError = when {
        minAcceptablePrice != null && offerAmount in 1 until minAcceptablePrice ->
            "Penawaran dibawah harga minimal: Rp.${formatDigitGroups(minAcceptablePrice)}"
        offerAmount > productPrice -> "Penawaran melebihi harga produk"
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Filled.Close, contentDescription = "Tutup")
            }
            Text(
                text = "Penawaran Produk",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Surface(
            shape = shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                OfferInfoRow(
                    label = "Harga Produk",
                    amount = formatDigitGroups(productPrice),
                    color = BluePrimary
                )
                Divider()
                OfferInfoRow(
                    label = "Jumlah harga yang dikurangi",
                    amount = formatDigitGroups(maxOf(discount, 0L)),
                    color = RedTertiary
                )
                Divider()
                Column(modifier = Modifier.padding(vertical = 12.dp)) {
                    Text(
                        text = "Berikan penawaranmu",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = "Rp.${formatDigitGroups(offerAmount)}",
                        onValueChange = { input ->
                            offerDigits = input.filter { it.isDigit() }.take(MAX_MONEY_DIGITS)
                        },
                        enabled = !isFixedPrice,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isFixedPrice) {
                        Text(
                            text = "Harga pas, penjual tidak menerima tawaran di bawah harga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
        val displayedError = amountError ?: errorMessage
        if (displayedError != null) {
            Text(
                text = displayedError,
                color = RedTertiary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Button(
            onClick = { onCreateOffer(offerAmount) },
            enabled = !isSubmitting && offerAmount > 0L && amountError == null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = shapes.small
        ) {
            Text(if (isSubmitting) submittingLabel else submitLabel)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun OfferInfoRow(label: String, amount: String, color: Color) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Text(
            text = "Rp.$amount",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

fun formatDigitGroups(amount: Long): String {
    if (amount <= 0L) return "0"
    return amount.toString().reversed().chunked(3).joinToString(".").reversed()
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun ItemDetailScreen2() {
    BarkoskuTheme {
        ItemDetailScreen(onNavigateBack = {}, onNavigateToDiskusi = {})
    }
}
