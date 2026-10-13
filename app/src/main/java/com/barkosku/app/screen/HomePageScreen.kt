package com.barkosku.app.screen

import android.content.res.Configuration
import android.annotation.SuppressLint
import android.location.Location
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.barkosku.app.R
import com.barkosku.app.data.CategoryRepository
import com.barkosku.app.data.GeocodingRepository
import com.barkosku.app.data.ResolvedLocation
import com.barkosku.app.data.RupiahThousandsVisualTransformation
import com.barkosku.app.data.categoryIconRes
import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.itemConditionToDbValue
import com.barkosku.app.data.rememberCurrentLocation
import com.barkosku.app.data.rememberLastKnownLocation
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDisplayCase
import com.barkosku.app.data.toDisplayLabel
import com.barkosku.app.data.toProvinceDisplayCase
import com.barkosku.app.model.ActivityRepository
import com.barkosku.app.model.BottomNavItemsRepository
import com.barkosku.app.model.Category
import com.barkosku.app.model.ChatRepository
import com.barkosku.app.model.ItemCondition
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.RecommendedSeller
import com.barkosku.app.model.SortOption
import com.barkosku.app.model.PopularCategoryRepository
import com.barkosku.app.model.UsedItem
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.BluePrimary3
import com.barkosku.app.ui.theme.BluePrimary3Dark
import com.barkosku.app.ui.theme.RedTertiary
import io.github.jan.supabase.auth.auth
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

@Composable
fun HomePageScreen(
    innerPadding: PaddingValues,
    onSearchBarClick: (String) -> Unit,
    onFavouriteClick: () -> Unit,
    onNotificationClick: () -> Unit,
    unreadNotificationCount: Int = 0,
    onCategoryClick: (Category) -> Unit = {},
    onBannerClick: (categoryId: String, categoryName: String) -> Unit = { _, _ -> },
    onSellerClick: (String) -> Unit = {},
    onItemClick: (String) -> Unit = {},
    onSellClick: () -> Unit = {},
    isSeller: Boolean = false,
) {
    var categories by remember { mutableStateOf<List<Category>>(emptyList()) }
    var nearbyItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var favoriteSellerItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var recommendedItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    var nearbySellers by remember { mutableStateOf<List<RecommendedSeller>>(emptyList()) }
    var isNearbyLoaded by remember { mutableStateOf(false) }
    val locationState = rememberCurrentLocation()
    val myLocation = locationState.location
    val locationLabel = rememberLocationLabel(myLocation, locationState.hasPermission, locationState.locationEnabled)

    LaunchedEffect(Unit) {
        categories = CategoryRepository.getCategories(parentId = null)
        ItemRepository.refreshFavourites()
        favoriteSellerItems = ItemRepository.getFavoriteSellerItems()
        recommendedItems = ItemRepository.getRecommendedItems()
    }

    LaunchedEffect(myLocation?.latitude, myLocation?.longitude) {
        val loc = myLocation ?: return@LaunchedEffect
        nearbyItems = ItemRepository.getItemsNearby(loc.latitude, loc.longitude)
        nearbySellers = ItemRepository.getNearbySellers(loc.latitude, loc.longitude)
        isNearbyLoaded = true
    }

    Scaffold(
        topBar = {
            HomeTopBar(
                onSearchBarClick = onSearchBarClick,
                onFavouriteClick = onFavouriteClick,
                onNotificationClick = onNotificationClick,
                unreadNotificationCount = unreadNotificationCount,
                locationLabel = locationLabel,
                onLocationClick = locationState.requestLocation,
            )
        }
    ) { innerPadding2 ->
        LazyColumn (
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding2)
                .padding(bottom = 24.dp)
        ) {

            item {
                ImageCarousel()
            }

            if (!isSeller) {
                item {
                    Text(
                        text = buildAnnotatedString {
                            append("Mau menjual sesuatu? ")
                            withStyle(SpanStyle(color = BluePrimary)) { append("Silakan klik disini.") }
                        },
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSellClick)
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }

            item {
                SectionTitle("Kategori Iklan")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, bottom = 36.dp, end = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    categories.chunked(4).forEach { rowCategories ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            rowCategories.forEach { category ->
                                Box(modifier = Modifier.weight(1f)) {
                                    CategoryItem(category, onClick = { onCategoryClick(category) })
                                }
                            }
                            repeat(4 - rowCategories.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                SectionTitle("Berdasarkan Lokasimu")
                if (nearbyItems.isEmpty()) {
                    NearbyEmptyState(
                        subject = "produk",
                        hasLocation = myLocation != null,
                        isLoaded = isNearbyLoaded,
                        onRequestLocation = locationState.requestLocation,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        modifier = Modifier
                            .padding(bottom = 36.dp)
                    ) {
                        items(nearbyItems) { item ->
                            ItemCard(item, onClick = { item.id?.let(onItemClick) })
                        }
                    }
                }
            }

            item {
                SectionTitle("Paling Sesuai Buatmu")
                if (recommendedItems.isEmpty()) {
                    Text(
                        text = "Belum ada rekomendasi untukmu - jelajahi produk lainnya di bawah",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 36.dp)
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        modifier = Modifier
                            .padding(bottom = 36.dp)
                    ) {
                        items(recommendedItems) { item ->
                            ItemCard(item, onClick = { item.id?.let(onItemClick) })
                        }
                    }
                }
            }

            item {
                SectionTitle("Terpopuler Saat ini")
                Row(
                    modifier = Modifier
                        .padding(bottom = 36.dp, start = 24.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        items(PopularCategoryRepository.popularCategories) { popularCategory ->
                            val categoryName = stringResource(popularCategory.name)
                            Column(
                                modifier = Modifier
                                    .clickable { onBannerClick(popularCategory.categoryId, categoryName) }
                            ) {
                                Image(
                                    painter = painterResource(popularCategory.imageRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(90.dp))
                                        .size(100.dp)
                                )
                                Text(
                                    text = categoryName,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionTitle("Cek Produk Penjual Favortimu")
                if (favoriteSellerItems.isEmpty()) {
                    Text(
                        text = "Favoritkan produk untuk melihat produk lain dari penjualnya di sini",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 36.dp)
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        modifier = Modifier
                            .padding(bottom = 36.dp)
                    ) {
                        items(favoriteSellerItems) { item ->
                            ItemCard(item, onClick = { item.id?.let(onItemClick) })
                        }
                    }
                }
            }

            item {
                Column (
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSystemInDarkTheme()) BluePrimary3Dark else BluePrimary3)
                        .padding(top = 16.dp, bottom = 100.dp)
                ) {
                    SectionTitle("Rekomendasi Penjual Berdasarkan\nLokasimu")
                    if (nearbySellers.isEmpty()) {
                        NearbyEmptyState(
                            subject = "penjual",
                            hasLocation = myLocation != null,
                            isLoaded = isNearbyLoaded,
                            onRequestLocation = locationState.requestLocation,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                        ) {
                            items(nearbySellers) { seller ->
                                StoreItemCard(seller, onClick = { onSellerClick(seller.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyEmptyState(
    subject: String,
    hasLocation: Boolean,
    isLoaded: Boolean,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        !hasLocation -> Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = BluePrimary)) { append("Aktifkan lokasi") }
                append(" untuk melihat $subject di sekitarmu")
            },
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = modifier
                .clickable(onClick = onRequestLocation)
                .padding(vertical = 8.dp)
        )
        isLoaded -> Text(
            text = "Belum ada $subject dalam radius ${ItemRepository.NEARBY_RADIUS_KM.toInt()} km dari lokasimu",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = modifier.padding(vertical = 8.dp)
        )
        else -> Box(modifier)
    }
}

@Composable
private fun StoreItemCard(seller: RecommendedSeller, onClick: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .width(276.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
        ) {
            SellerLogoImage(
                logoUrl = seller.logoUrl,
                contentDescription = "Foto profil",
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(42.dp)
                    .clip(RoundedCornerShape(22.dp))
            )
            Column() {
                Text(
                    text = seller.shopName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(bottom = 2.dp)
                )
                if (seller.isVerified) {
                    Text(
                        text = "Terverifikasi",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(0.5f))
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .padding(8.dp, 4.dp)
                    )
                }
                if (seller.cityName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(12.dp)
                        )
                        Text(
                            text = seller.cityName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .padding(end = 2.dp)
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(color = MaterialTheme.colorScheme.outlineVariant)
        )

        Text(
            text = "Informasi Penjual lihat disini",
            fontSize = 14.sp,
            fontWeight = FontWeight.Light,
            modifier = Modifier
                .padding(vertical = 8.dp, horizontal = 12.dp)
        )
    }
}

private const val DEFAULT_SEARCH_RADIUS_KM = ItemRepository.NEARBY_RADIUS_KM

private fun ResolvedLocation.shortLabel(): String =
    listOfNotNull(kabupatenKota?.name?.toDisplayCase(), provinsi?.name?.toProvinceDisplayCase())
        .joinToString(", ")
        .ifBlank { formattedAddress }

@Composable
private fun rememberLocationLabel(location: Location?, hasPermission: Boolean, locationEnabled: Boolean): String {
    var label by remember { mutableStateOf("Mencari lokasi...") }
    LaunchedEffect(location?.latitude, location?.longitude) {
        val loc = location ?: return@LaunchedEffect
        label = GeocodingRepository.reverseGeocode(loc.latitude, loc.longitude)?.shortLabel()
            ?: "Lokasi tidak ditemukan"
    }
    return if (!hasPermission || !locationEnabled) "Aktifkan Lokasi" else label
}

@Composable
private fun HomeTopBar(
    onSearchBarClick: (String) -> Unit,
    onFavouriteClick: () -> Unit,
    onNotificationClick: () -> Unit,
    unreadNotificationCount: Int = 0,
    locationLabel: String,
    onLocationClick: () -> Unit,
) {
    var searchText by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
    ) {
        Image(
            painter = painterResource(R.drawable.topbar_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(24.dp, 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomSearchBar(
                    searchText = searchText,
                    placeholder = "Cari Produk Impianmu",
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    onSearchTextChange = { searchText = it },
                    onSearch = { if (it.isNotBlank()) onSearchBarClick(it) },
                )
                IconButton(
                    onClick = { onFavouriteClick() }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.heart),
                        contentDescription = "Favorit",
                        tint = Color.White,
                    )
                }
                Box {
                    IconButton(
                        onClick = { onNotificationClick() }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.bell),
                            contentDescription = "Notifikasi",
                            tint = Color.White
                        )
                    }
                    if (unreadNotificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .background(RedTertiary, CircleShape)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable(onClick = onLocationClick)
                    .padding(vertical = 8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.location),
                    contentDescription = "Favorit",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(20.dp)
                )
                Text(
                    text = "Lokasi: $locationLabel",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White,
                    modifier = Modifier
                        .padding(end = 2.dp)
                )
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = "Aktifkan lokasi",
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun ImageCarousel(modifier: Modifier = Modifier) {
    val imageList = listOf(
        R.drawable.homepage_carousel1,
        R.drawable.homepage_carousel2,
        R.drawable.homepage_carousel1
    )
    val pagerState = rememberPagerState { imageList.size }

    Column(
        modifier = modifier
            .defaultMinSize(300.dp)
            .fillMaxWidth()
            .padding(bottom = 18.dp, top = 20.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 30.dp),
            pageSpacing = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) { page ->
            Image(
                painter = painterResource(imageList[page]),
                contentDescription = "Additional information",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .graphicsLayer {
                        val pageOffset =
                            (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).absoluteValue
                        lerp(
                            start = 75.dp,
                            stop = 100.dp,
                            fraction = 1f - pageOffset.coerceIn(0f, 1f)
                        ).also { scale ->
                            scaleY = scale / 100.dp
                        }
                    }
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            repeat(imageList.size) { index ->
                val isActive = pagerState.currentPage == index

                Box(
                    modifier = Modifier
                        .padding(end = 20.dp)
                        .width(if (isActive) 12.dp else 8.dp)
                        .height(if (isActive) 12.dp else 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isActive)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                        )
                )
            }
        }

    }
}

@Composable
fun TrapezoidSectionIndicator(heightDp: Int = 24) {
    val trapezoidShape = GenericShape { size, _ ->
        moveTo(0f, 0f)
        lineTo(size.width, size.height * 0.2f)
        lineTo(size.width, size.height * 0.8f)
        lineTo(0f, size.height)
        close()
    }
    Box(
        modifier = Modifier
            .width(10.dp)
            .height(heightDp.dp)
            .background(BluePrimary, shape = trapezoidShape)
    )
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .padding(bottom = 20.dp, start = 24.dp)
    )
}

@Composable
private fun CategoryItem(category: Category, onClick: () -> Unit = {}) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(50.dp)
                .height(55.dp)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
        ) {
            Image(
                painter = painterResource(
                    categoryIconRes[category.iconKey] ?: R.drawable.category_lainnya
                ),
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
            )
        }
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ItemCard(
    item: UsedItem,
    showOptions: Boolean = false,
    onClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onChatPenjualClick: () -> Unit = {},
    showChatPenjual: Boolean = true,
) {
    Column(
        modifier = Modifier
            .width(152.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 8.dp)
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
                    .background(
                        MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(0.dp, 4.dp, 0.dp, 0.dp)
                    )
                    .align(Alignment.BottomStart)
            )
            Text(
                text = item.condition.toDisplayLabel(),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 14.sp,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 2.dp)
            )
        }
        Text(
            text = item.city,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 2,
            modifier = Modifier
                .padding(bottom = 4.dp)
        )
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(bottom = 4.dp)
        )
        Text(
            text = item.price,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.tertiary,
            maxLines = 1,
        )

        if (showOptions) {
            Row() {
                OutlinedIconButton(
                    shape = shapes.small,
                    border = BorderStroke(1.dp, Color.Black.copy(0.3f)),
                    onClick = onMenuClick
                ) {
                    Icon(
                        painter = painterResource(R.drawable.three_dots),
                        contentDescription = "",
                        tint = Color.Black.copy(0.3f)
                    )
                }
                if (showChatPenjual) {
                    OutlinedButton(
                        shape = shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        onClick = onChatPenjualClick,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = "Chat Penjual"
                        )
                    }
                }
            }

        }
    }
}

@Composable
fun SellerLogoImage(
    logoUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    if (logoUrl != null) {
        AsyncImage(
            model = logoUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFFBDBDBD)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.fillMaxSize(0.6f),
            )
        }
    }
}

@Composable
fun SellerBannerImage(
    bannerUrl: String?,
    modifier: Modifier = Modifier,
) {
    if (bannerUrl != null) {
        AsyncImage(
            model = bannerUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFFBDBDBD)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(48.dp),
            )
        }
    }
}

@Composable
fun ItemPhotoImage(
    photoUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (photoUrl != null) {
        AsyncImage(
            model = photoUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFFBDBDBD)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.fillMaxSize(0.5f),
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun HomePageScreen2() {
    BarkoskuTheme {
        Scaffold(
            bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomNavItemsRepository.bottomNavItems.forEach { item ->
                            NavigationBarItem(
                                selected = false,
                                onClick = {},
                                icon = {
                                    Icon(
                                        painter = painterResource(item.icon),
                                        contentDescription = stringResource(item.screen.title),
                                        tint = if (item.screen === BarkoskuScreen.Home) MaterialTheme.colorScheme.primary else Color.Black.copy(0.5f),
                                    )
                                },
                                label = {
                                    Text(text = stringResource(item.screen.title))
                                }
                            )
                        }
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) { innerPadding ->
            HomePageScreen(
                innerPadding, {}, {}, {}
            )
        }
    }
}

@Composable
fun FavouriteItemsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String) -> Unit = {},
) {
    var searchText by remember { mutableStateOf("") }
    var committedSearchText by remember { mutableStateOf("") }
    var favouriteItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    val favouriteIds by ItemRepository.favouriteItemIds.collectAsState()
    var menuTargetItem by remember { mutableStateOf<UsedItem?>(null) }
    var isStartingChat by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentUserId = remember { supabase.auth.currentUserOrNull()?.id }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectedConditions by remember { mutableStateOf<Set<ItemCondition>>(emptySet()) }
    var minPrice by remember { mutableStateOf<Long?>(null) }
    var maxPrice by remember { mutableStateOf<Long?>(null) }
    var selectedSort by remember { mutableStateOf(SortOption.RELEVAN) }
    var radiusKm by remember { mutableStateOf<Double?>(null) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedCategoryName by remember { mutableStateOf<String?>(null) }
    var selectedCategoryMatchIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var categoryOptions by remember { mutableStateOf<List<Category>>(emptyList()) }

    val locationState = rememberCurrentLocation()
    val myLocation = locationState.location

    LaunchedEffect(Unit) {
        favouriteItems = ItemRepository.getFavouriteItems()
        categoryOptions = CategoryRepository.getCategories(parentId = null)
    }

    LaunchedEffect(selectedCategoryId) {
        val catId = selectedCategoryId
        selectedCategoryMatchIds = if (catId == null) {
            emptySet()
        } else {
            val children = CategoryRepository.getCategories(parentId = catId)
            if (children.isEmpty()) setOf(catId) else children.map { it.id }.toSet()
        }
    }

    fun distanceKmTo(item: UsedItem): Float? {
        val loc = myLocation
        val lat = item.latitude
        val lng = item.longitude
        if (loc == null || lat == null || lng == null) return null
        val results = FloatArray(1)
        Location.distanceBetween(loc.latitude, loc.longitude, lat, lng, results)
        return results[0] / 1000f
    }

    val displayedItems = remember(
        favouriteItems, favouriteIds, committedSearchText, selectedConditions,
        selectedCategoryId, selectedCategoryMatchIds, minPrice, maxPrice, selectedSort, radiusKm,
        myLocation?.latitude, myLocation?.longitude,
    ) {
        var result = favouriteItems.filter { it.id in favouriteIds }
        if (committedSearchText.isNotBlank()) {
            result = result.filter { it.name.contains(committedSearchText, ignoreCase = true) }
        }
        if (selectedConditions.isNotEmpty()) {
            result = result.filter { it.condition in selectedConditions }
        }
        if (selectedCategoryId != null) {
            result = result.filter { it.categoryId in selectedCategoryMatchIds }
        }
        minPrice?.let { min -> result = result.filter { it.priceValue >= min } }
        maxPrice?.let { max -> result = result.filter { it.priceValue <= max } }
        radiusKm?.let { radius ->
            result = result.filter { item -> distanceKmTo(item)?.let { it <= radius } ?: false }
        }
        when (selectedSort) {
            SortOption.TERMURAH -> result.sortedBy { it.priceValue }
            SortOption.TERDEKAT -> result.sortedBy { distanceKmTo(it) ?: Float.MAX_VALUE }
            SortOption.TERBARU, SortOption.RELEVAN -> result.sortedByDescending { it.createdAt.orEmpty() }
        }
    }

    fun startChat(item: UsedItem) {
        val itemId = item.id
        val sellerId = item.sellerId
        if (isStartingChat || itemId == null || sellerId == null) return
        isStartingChat = true
        scope.launch {
            val conversation = ChatRepository.getOrCreateConversation(itemId, sellerId)
            isStartingChat = false
            conversation?.let { onNavigateToChat(it.id) }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            FilterBottomSheetContent(
                appliedConditions = selectedConditions,
                appliedMinPrice = minPrice,
                appliedMaxPrice = maxPrice,
                appliedRadiusKm = radiusKm,
                hasLocation = myLocation != null,
                categoryOptions = categoryOptions,
                appliedCategoryId = selectedCategoryId,
                onApply = { conditions, min, max, radius, categoryId ->
                    selectedConditions = conditions
                    minPrice = min
                    maxPrice = max
                    radiusKm = radius
                    selectedCategoryId = categoryId
                    selectedCategoryName = categoryOptions.firstOrNull { it.id == categoryId }?.name
                    showFilterSheet = false
                },
            )
        }
    }
    if (showSortSheet) {
        UrutkanBottomSheet(
            selectedSort = selectedSort,
            onSortSelected = {
                selectedSort = it
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = BarkoskuScreen.Favourite.title,
                authTopAppBarType = AuthTopAppBarType.PageTitle,
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            CustomSearchBar(
                searchText = searchText,
                placeholder = "Cari Produk Favorit",
                onSearchTextChange = { searchText = it },
                onSearch = { committedSearchText = it },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .height(35.dp)
                        .clickable { showFilterSheet = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.filter),
                            contentDescription = "Filter Icon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Filter",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .height(35.dp)
                        .clickable { showSortSheet = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.search),
                            contentDescription = "Sort Icon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Urutkan",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            val hasActiveFilters = selectedCategoryId != null ||
                selectedConditions.isNotEmpty() ||
                minPrice != null ||
                maxPrice != null ||
                selectedSort != SortOption.RELEVAN ||
                radiusKm != null
            if (hasActiveFilters) {
                ActiveFiltersRow(
                    categoryName = selectedCategoryName,
                    onClearCategory = { selectedCategoryId = null; selectedCategoryName = null },
                    conditions = selectedConditions,
                    onRemoveCondition = { condition -> selectedConditions = selectedConditions - condition },
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    onClearPrice = { minPrice = null; maxPrice = null },
                    sortOption = selectedSort,
                    onClearSort = { selectedSort = SortOption.RELEVAN },
                    radiusKm = radiusKm,
                    onClearRadius = { radiusKm = null },
                    contentPadding = PaddingValues(0.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (displayedItems.isEmpty()) {
                Text(
                    text = if (favouriteItems.isEmpty()) {
                        "Belum ada produk favorit"
                    } else {
                        "Tidak ada produk favorit yang cocok dengan filter"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    textAlign = TextAlign.Center,
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(displayedItems, key = { it.id ?: it.name }) { item ->
                        ItemCard(
                            item,
                            showOptions = true,
                            onMenuClick = { menuTargetItem = item },
                            onChatPenjualClick = { startChat(item) },
                            showChatPenjual = item.sellerId != currentUserId,
                        )
                    }
                }
            }
        }

    }

    val targetItem = menuTargetItem
    if (targetItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { menuTargetItem = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = { menuTargetItem = null },
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Tutup")
                }
                Text(
                    text = "Hapus dari Favorit",
                    fontSize = 16.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            targetItem.id?.let { ItemRepository.toggleFavourite(it) }
                            menuTargetItem = null
                        }
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                )
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun CustomSearchBar(
    searchText: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearchTextChange: (String) -> Unit = {},
    onSearch: (String) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    BasicTextField(
        value = searchText,
        onValueChange = onSearchTextChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearch(searchText)
            keyboardController?.hide()
        }),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shapes.small)
            .border(1.dp, MaterialTheme.colorScheme.outline, shapes.small),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(40.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.search),
                    contentDescription = "Cari",
                    modifier = Modifier
                        .padding(start = 16.dp, end = 8.dp)
                        .size(18.dp)
                        .clickable {
                            onSearch(searchText)
                            keyboardController?.hide()
                        },
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    if (searchText.isBlank()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}

@Composable
fun <T> SmallDropdownMenu(
    label: String,
    notSetLabel: String? = null,
    items: List<T>,
    selectedIndex: Int = -1,
    onItemSelected: (index: Int, item: T) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    selectedItemToString: (T) -> String = { it.toString() },
    drawItem: @Composable (T, Boolean, Boolean, () -> Unit) -> Unit = { item, selected, itemEnabled, onClick ->
        SmallDropdownMenuItem(
            text = item.toString(),
            selected = selected,
            enabled = itemEnabled,
            onClick = onClick
        )
    }
) {
    var expanded by remember { mutableStateOf(false) }
    var value = items.getOrNull(selectedIndex)?.let { selectedItemToString(it) } ?: ""

    Box (modifier = modifier.height(IntrinsicSize.Min)) {
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outline, shapes.small),
            decorationBox = { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .height(38.dp)
                        .padding(horizontal = 8.dp)
                ) {
                    if (value.isBlank()) {
                        Text(
                            text = label,
                            maxLines = 1,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        )
                    } else {
                        innerTextField()
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = "",
                        modifier = Modifier
                            .padding(0.dp)
                    )
                }
            }
        )
        
        Surface(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 8.dp)
                .clip(shapes.extraSmall)
                .size(2.dp)
                .clickable(enabled = enabled) { expanded = true },
            color = Color.Transparent
        ) {}
    }

    if (expanded) {
        Dialog(
            onDismissRequest = { expanded = false }
        ) {
            BarkoskuTheme {
                Surface(
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val listState = rememberLazyListState()
                    if (selectedIndex > -1) {
                        LaunchedEffect("ScrollToSelected") {
                            listState.scrollToItem(index = selectedIndex)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (notSetLabel != null) {
                            item {
                                SmallDropdownMenuItem(
                                    text = notSetLabel,
                                    selected = false,
                                    enabled = false,
                                    onClick = { }
                                )
                            }
                        }
                        itemsIndexed(items) { index, item ->
                            val selectedItem = index == selectedIndex
                            drawItem(
                                item,
                                selectedItem,
                                true
                            ) {
                                onItemSelected(index, item)
                                expanded = false
                            }

                            if (index < items.lastIndex) {
                                Divider(Modifier.padding(horizontal = 16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallDropdownMenuItem(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(0.5f)
        selected -> MaterialTheme.colorScheme.primary.copy(1f)
        else -> MaterialTheme.colorScheme.onSurface.copy(1f)
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier = Modifier
                .clickable(enabled) { onClick() }
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun FavouriteItemsScreen2() {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
        ) {
            FavouriteItemsScreen(onNavigateBack = {})
        }
    }
}

@Composable
fun StatefulSearchBar(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: (String) -> Unit = {},
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    BasicTextField(
        value = searchText,
        onValueChange = onSearchTextChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearch(searchText)
            keyboardController?.hide()
        }),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shapes.small)
            .border(1.dp, MaterialTheme.colorScheme.outline, shapes.small),
        decorationBox = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(40.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.search),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 16.dp, end = 8.dp)
                        .size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    if (searchText.isBlank()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}

@Composable
fun SearchItemsScreen(
    hasItems: Boolean = true,
    categoryId: String? = null,
    categoryName: String? = null,
    initialSearchQuery: String? = null,
    onNavigateBack: () -> Unit,
    onItemClick: (String) -> Unit = {},
    onSellerClick: (String) -> Unit = {},
) {
    var searchText by remember { mutableStateOf(initialSearchQuery ?: "") }
    var committedSearchText by remember { mutableStateOf(initialSearchQuery ?: "") }
    var activeCategoryId by remember { mutableStateOf(categoryId) }
    var activeCategoryName by remember { mutableStateOf(categoryName) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    StatefulSearchBar(
                        searchText = searchText,
                        onSearchTextChange = { searchText = it },
                        onSearch = { committedSearchText = it },
                        placeholder = activeCategoryName ?: "Cari di Barkosku",
                        modifier = Modifier.padding(end = 18.dp)
                    )
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                        .graphicsLayer {
                            shadowElevation = 8.dp.toPx()
                            shape = RectangleShape
                            clip = false
                    },
                navigationIcon = {
                    IconButton(onClick = {onNavigateBack()}) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.button_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (hasItems) {
            SearchPageResults(
                innerPadding,
                committedSearchText,
                categoryId = activeCategoryId,
                categoryName = activeCategoryName,
                onCategoryCleared = {
                    activeCategoryId = null
                    activeCategoryName = null
                },
                onItemClick = onItemClick,
                onSellerClick = onSellerClick,
            )
        } else {
            EmptySearchPage(innerPadding)
        }
    }
}


@Composable
private fun SearchPageResults(
    innerPadding: PaddingValues,
    searchText: String,
    categoryId: String? = null,
    categoryName: String? = null,
    onCategoryCleared: () -> Unit = {},
    onItemClick: (String) -> Unit = {},
    onSellerClick: (String) -> Unit = {},
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var selectedConditions by remember { mutableStateOf<Set<ItemCondition>>(emptySet()) }
    var minPrice by remember { mutableStateOf<Long?>(null) }
    var maxPrice by remember { mutableStateOf<Long?>(null) }
    var selectedSort by remember { mutableStateOf(SortOption.RELEVAN) }
    val cachedLocation = rememberLastKnownLocation()
    var radiusKm by remember { mutableStateOf(if (cachedLocation != null) DEFAULT_SEARCH_RADIUS_KM else null) }
    var hasAppliedDefaultRadius by remember { mutableStateOf(cachedLocation != null) }
    val locationState = rememberCurrentLocation()
    val myLocation = locationState.location
    val effectiveLat = myLocation?.latitude ?: cachedLocation?.first
    val effectiveLng = myLocation?.longitude ?: cachedLocation?.second
    val hasLocation = effectiveLat != null && effectiveLng != null
    val locationLabel = rememberLocationLabel(myLocation, locationState.hasPermission, locationState.locationEnabled)

    LaunchedEffect(myLocation?.latitude, myLocation?.longitude) {
        if (!hasAppliedDefaultRadius && myLocation != null) {
            radiusKm = DEFAULT_SEARCH_RADIUS_KM
            hasAppliedDefaultRadius = true
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            FilterBottomSheetContent(
                appliedConditions = selectedConditions,
                appliedMinPrice = minPrice,
                appliedMaxPrice = maxPrice,
                appliedRadiusKm = radiusKm,
                hasLocation = hasLocation,
                onApply = { conditions, min, max, radius, _ ->
                    selectedConditions = conditions
                    minPrice = min
                    maxPrice = max
                    radiusKm = radius
                    hasAppliedDefaultRadius = true
                    showFilterSheet = false
                },
            )
        }
    }
    if (showSortSheet) {
        UrutkanBottomSheet(
            selectedSort = selectedSort,
            onSortSelected = {
                selectedSort = it
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }

    var filteredItems by remember { mutableStateOf<List<UsedItem>>(emptyList()) }
    LaunchedEffect(
        categoryId, searchText, selectedConditions, minPrice, maxPrice, selectedSort, radiusKm,
        effectiveLat, effectiveLng,
    ) {
        filteredItems = ItemRepository.getItems(
            categoryId = categoryId,
            searchQuery = searchText.ifBlank { null },
            conditions = selectedConditions,
            sortBy = selectedSort,
            minPrice = minPrice,
            maxPrice = maxPrice,
            userLat = effectiveLat,
            userLng = effectiveLng,
            radiusKm = radiusKm,
        )
        ActivityRepository.logSearch(
            queryText = searchText.ifBlank { null },
            categoryId = categoryId,
            conditions = selectedConditions,
            minPrice = minPrice,
            maxPrice = maxPrice,
            sortBy = selectedSort,
            radiusKm = radiusKm,
            userLat = effectiveLat,
            userLng = effectiveLng,
            resultCount = filteredItems.size,
        )
    }

    var nearbySellers by remember { mutableStateOf<List<RecommendedSeller>>(emptyList()) }
    LaunchedEffect(effectiveLat, effectiveLng) {
        val lat = effectiveLat ?: return@LaunchedEffect
        val lng = effectiveLng ?: return@LaunchedEffect
        nearbySellers = ItemRepository.getNearbySellers(lat, lng)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.location),
                    contentDescription = "Location",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(18.dp)
                )
                Text(
                    text = "Lokasi: $locationLabel",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .padding(end = 2.dp)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Dropdown",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .size(24.dp)
                )
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .height(35.dp)
                        .clickable { showFilterSheet = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.filter),
                            contentDescription = "Filter Icon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Filter",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .height(35.dp)
                        .clickable { showSortSheet = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.search),
                            contentDescription = "Sort Icon",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = "Urutkan",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        val hasActiveFilters = categoryName != null ||
            selectedConditions.isNotEmpty() ||
            minPrice != null ||
            maxPrice != null ||
            selectedSort != SortOption.RELEVAN ||
            radiusKm != null
        if (hasActiveFilters) {
            item {
                ActiveFiltersRow(
                    categoryName = categoryName,
                    onClearCategory = onCategoryCleared,
                    conditions = selectedConditions,
                    onRemoveCondition = { condition -> selectedConditions = selectedConditions - condition },
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    onClearPrice = { minPrice = null; maxPrice = null },
                    sortOption = selectedSort,
                    onClearSort = { selectedSort = SortOption.RELEVAN },
                    radiusKm = radiusKm,
                    onClearRadius = { radiusKm = null; hasAppliedDefaultRadius = true },
                )
            }
        }

        if (nearbySellers.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(nearbySellers) { seller ->
                            StoreItemCard(seller, onClick = { onSellerClick(seller.id) })
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = if (searchText.isNotBlank()) {
                        "“$searchText” (${filteredItems.size} produk ditemukan)"
                    } else {
                        "${filteredItems.size} produk ditemukan"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val chunkedItems = filteredItems.chunked(2)
        items(chunkedItems) { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    ItemCard(
                        pair[0],
                        showOptions = false,
                        onClick = { pair[0].id?.let(onItemClick) },
                    )
                }
                Box(
                    modifier = Modifier.weight(1f)
                ) {
                    if (pair.size > 1) {
                        ItemCard(
                            pair[1],
                            showOptions = false,
                            onClick = { pair[1].id?.let(onItemClick) },
                        )
                    } else {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun EmptySearchPage(innerPadding: PaddingValues) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(innerPadding)
            .padding(top = 180.dp)
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
    ) {
        Image(
            painter = painterResource(R.drawable.no_result),
            contentDescription = null,
            modifier = Modifier
                .padding(bottom = 36.dp)
        )
        Text(
            text = "Oops, Riwayat Pencarianmu Kosong",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .padding(bottom = 4.dp)
        )
        Text(
            text = "Lagi cari iklan apa, nih?\nCoba cari Iklan yang kamu mau di Barkosku ✨",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SearchItemsScreen2() {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
        ) {
            SearchItemsScreen(false, onNavigateBack = {})
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SearchItemsScreen3() {
    BarkoskuTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
        ) {
            SearchItemsScreen(true, onNavigateBack = {})
        }
    }
}

@Composable
private fun UrutkanBottomSheet(
    selectedSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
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
                    imageVector = Icons.Filled.Close,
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

        SortOption.entries.forEachIndexed { index, option ->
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
                        unselectedColor = MaterialTheme.colorScheme.outlineVariant,
                    )
                )
            }
            if (index < SortOption.entries.lastIndex) {
                Divider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private val radiusOptionsKm = listOf(1.0, 5.0, 10.0, 25.0, 50.0)

private fun Double.toRadiusLabel(): String =
    if (this == this.toLong().toDouble()) "${this.toLong()} km" else "$this km"

@Composable
private fun FilterBottomSheetContent(
    appliedConditions: Set<ItemCondition> = emptySet(),
    appliedMinPrice: Long? = null,
    appliedMaxPrice: Long? = null,
    appliedRadiusKm: Double? = null,
    hasLocation: Boolean = false,
    categoryOptions: List<Category> = emptyList(),
    appliedCategoryId: String? = null,
    onApply: (Set<ItemCondition>, Long?, Long?, Double?, String?) -> Unit = { _, _, _, _, _ -> },
) {
    val conditionsRow1 = listOf("Baru", "Seperti Baru", "Jarang Dipakai")
    val conditionsRow2 = listOf("Sering Dipakai")
    val locationsRow1 = listOf("Kota Yogyakarta", "Bandung", "Kota Madiun")
    val locationsRow2 = listOf("Kota Surabaya", "Kota Semarang", "Karawang")
    val moreLocations = listOf("Kota Bogor", "Kota Malang", "Kota Bekasi")
    val selectedConditions = remember {
        mutableStateOf(appliedConditions.map { it.toDisplayLabel() }.toSet())
    }
    val selectedLocations = remember { mutableStateOf(setOf<String>()) }
    var showMoreLocations by remember { mutableStateOf(false) }
    var minPrice by remember { mutableStateOf(appliedMinPrice?.toString() ?: "") }
    var maxPrice by remember { mutableStateOf(appliedMaxPrice?.toString() ?: "") }
    var selectedRadiusKm by remember { mutableStateOf(appliedRadiusKm) }
    var selectedCategoryId by remember { mutableStateOf(appliedCategoryId) }

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp)
        ) {
            Text(
                text = "Filter",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Atur Ulang",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable {
                        selectedConditions.value = emptySet()
                        selectedLocations.value = emptySet()
                        showMoreLocations = false
                        minPrice = ""
                        maxPrice = ""
                        selectedRadiusKm = null
                        selectedCategoryId = null
                    }
                    .padding(4.dp)
            )
        }

        if (categoryOptions.isNotEmpty()) {
            FilterSectionHeader("Kategori")
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                categoryOptions.forEach { category ->
                    val sel = selectedCategoryId == category.id
                    ConditionChip(category.name, sel) {
                        selectedCategoryId = if (sel) null else category.id
                    }
                }
            }
            Spacer(modifier = Modifier.height(21.dp))
        }

        FilterSectionHeader("Jarak")
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .horizontalScroll(rememberScrollState())
        ) {
            radiusOptionsKm.forEach { radius ->
                val sel = selectedRadiusKm == radius
                ConditionChip(radius.toRadiusLabel(), sel) {
                    if (hasLocation) selectedRadiusKm = if (sel) null else radius
                }
            }
        }
        if (!hasLocation) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Aktifkan izin lokasi untuk memakai filter jarak",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        Spacer(modifier = Modifier.height(21.dp))

        FilterSectionHeader("Kondisi")
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            conditionsRow1.forEach { c ->
                val sel = c in selectedConditions.value
                ConditionChip(c, sel) {
                    selectedConditions.value =
                        if (sel) selectedConditions.value - c else selectedConditions.value + c
                }
            }
        }
        Spacer(modifier = Modifier.height(9.dp))
        Row(modifier = Modifier.padding(horizontal = 20.dp)) {
            conditionsRow2.forEach { c ->
                val sel = c in selectedConditions.value
                ConditionChip(c, sel) {
                    selectedConditions.value =
                        if (sel) selectedConditions.value - c else selectedConditions.value + c
                }
            }
        }

        Spacer(modifier = Modifier.height(21.dp))

        FilterSectionHeader(
            title = "Lokasi Penjual",
            trailing = {
                Text(
                    text = "Lihat Lokasi Lainnya ->",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = BluePrimary,
                    modifier = Modifier.clickable { showMoreLocations = !showMoreLocations }
                )
            }
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            locationsRow1.forEach { loc ->
                val sel = loc in selectedLocations.value
                ConditionChip(loc, sel) {
                    selectedLocations.value =
                        if (sel) selectedLocations.value - loc else selectedLocations.value + loc
                }
            }
        }
        Spacer(modifier = Modifier.height(9.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            locationsRow2.forEach { loc ->
                val sel = loc in selectedLocations.value
                ConditionChip(loc, sel) {
                    selectedLocations.value =
                        if (sel) selectedLocations.value - loc else selectedLocations.value + loc
                }
            }
        }
        if (showMoreLocations) {
            Spacer(modifier = Modifier.height(9.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                moreLocations.forEach { loc ->
                    val sel = loc in selectedLocations.value
                    ConditionChip(loc, sel) {
                        selectedLocations.value =
                            if (sel) selectedLocations.value - loc else selectedLocations.value + loc
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(21.dp))

        FilterSectionHeader("Harga")
        Spacer(modifier = Modifier.height(15.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            OutlinedTextField(
                value = minPrice,
                onValueChange = { minPrice = it.filter(Char::isDigit) },
                label = { Text("Harga Min", fontSize = 12.sp) },
                placeholder = { Text("0") },
                leadingIcon = {
                    Text(text = "RP", fontWeight = FontWeight.Bold)
                },
                visualTransformation = RupiahThousandsVisualTransformation,
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(40.dp)
                    .padding(top = 8.dp)
            ) {
                Text("–", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            OutlinedTextField(
                value = maxPrice,
                onValueChange = { maxPrice = it.filter(Char::isDigit) },
                label = { Text("Harga Maks", fontSize = 12.sp) },
                placeholder = { Text("0") },
                leadingIcon = {
                    Text(text = "RP", fontWeight = FontWeight.Bold)
                },
                visualTransformation = RupiahThousandsVisualTransformation,
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                val conditions = selectedConditions.value
                    .mapNotNull { itemConditionToDbValue(it) }
                    .toSet()
                onApply(conditions, minPrice.toLongOrNull(), maxPrice.toLongOrNull(), selectedRadiusKm, selectedCategoryId)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D75FF)),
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
private fun FilterSectionHeader(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp)
            .height(24.dp)
    ) {
        TrapezoidSectionIndicator()
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
private fun ConditionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(
            1.dp,
            if (selected) Color(0xFF9CD7F8) else MaterialTheme.colorScheme.outlineVariant
        ),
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
private fun ActiveFiltersRow(
    categoryName: String?,
    onClearCategory: () -> Unit,
    conditions: Set<ItemCondition>,
    onRemoveCondition: (ItemCondition) -> Unit,
    minPrice: Long?,
    maxPrice: Long?,
    onClearPrice: () -> Unit,
    sortOption: SortOption,
    onClearSort: () -> Unit,
    radiusKm: Double?,
    onClearRadius: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp),
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = contentPadding,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        if (categoryName != null) {
            item(key = "category") {
                FilterBadge(categoryName, onClear = onClearCategory)
            }
        }
        items(conditions.toList(), key = { "condition-${it.name}" }) { condition ->
            FilterBadge(condition.toDisplayLabel(), onClear = { onRemoveCondition(condition) })
        }
        if (minPrice != null || maxPrice != null) {
            item(key = "price") {
                val label = when {
                    minPrice != null && maxPrice != null ->
                        "${formatRupiah(minPrice)} - ${formatRupiah(maxPrice)}"
                    minPrice != null -> "Min ${formatRupiah(minPrice)}"
                    else -> "Maks ${formatRupiah(maxPrice!!)}"
                }
                FilterBadge(label, onClear = onClearPrice)
            }
        }
        if (sortOption != SortOption.RELEVAN) {
            item(key = "sort") {
                FilterBadge(sortOption.label, onClear = onClearSort)
            }
        }
        if (radiusKm != null) {
            item(key = "radius") {
                FilterBadge("Radius ${radiusKm.toRadiusLabel()}", onClear = onClearRadius)
            }
        }
    }
}

@Composable
private fun FilterBadge(text: String, onClear: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFF9CD7F8)),
        color = Color(0xFFE6FAFF),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                color = Color(0xFF2099BA),
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Hapus filter $text",
                tint = Color(0xFF2099BA),
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onClear() }
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun FilterBottomSheetPreview() {
    FilterBottomSheetContent()
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun UrutkanBottomSheetPreview() {
    UrutkanBottomSheet(selectedSort = SortOption.RELEVAN, onSortSelected = {}) {}
}