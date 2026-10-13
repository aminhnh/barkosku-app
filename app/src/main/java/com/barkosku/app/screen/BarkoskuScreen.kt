package com.barkosku.app.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.net.Uri
import androidx.compose.runtime.collectAsState
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.barkosku.app.R
import com.barkosku.app.data.TambahIklanDraftStore
import com.barkosku.app.data.TambahIklanRoutingContext
import com.barkosku.app.data.clearItemPhotos
import com.barkosku.app.data.deleteStaleItemPhotos
import com.barkosku.app.data.supabase
import com.barkosku.app.model.BottomNavItemsRepository
import com.barkosku.app.model.ChatRepository
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.model.Notification
import com.barkosku.app.model.NotificationRepository
import com.barkosku.app.model.NotificationType
import com.barkosku.app.model.Profile
import com.barkosku.app.model.SellerProfileLocationUpdate
import com.barkosku.app.ui.view_model.SignupViewModel
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.RedTertiary
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val STALE_PHOTO_AGE_MILLIS = 24L * 60 * 60 * 1000

enum class BarkoskuScreen(
    @StringRes val title: Int
) {
    Onboarding(
        title = R.string.page_title_onboarding
    ),
    AccountSignup(
        title = R.string.page_title_signup
    ),
    Login(
        title = R.string.page_title_login
    ),
    SellerSignup(
        title = R.string.page_title_signup
    ),
    SellerSignupLocation(
        title = R.string.page_title_lokasi_penjual
    ),
    LocationPicker(
        title = R.string.page_title_location_picker
    ),

    Home(
        title = R.string.page_title_home
    ),
    Chat(
        title = R.string.page_title_chat
    ),
    PostAds(
        title = R.string.page_title_post_ads
    ),
    MyAds(
        title = R.string.page_title_my_ads
    ),
    Account(
        title = R.string.page_title_my_account
    ),

    Favourite(
        title = R.string.page_title_favourite
    ),
    Notifikasi(
        title = R.string.page_title_notifikasi
    ),
    SearchItems(
        title = R.string.page_title_favourite
    ),
    ItemDetail(
        title = R.string.page_title_item_detail
    ),
    BuatDiskusi(
        title = R.string.page_title_buat_diskusi
    ),
    SemuaDiskusi(
        title = R.string.page_title_semua_diskusi
    ),
    SellerChat(
        title = R.string.page_title_seller_chat
    ),
    Statistik(
        title = R.string.page_title_statistik
    ),
    DaftarIklan(
        title = R.string.page_title_daftar_iklan
    ),
    SellerProfile(
        title = R.string.page_title_seller_profile
    ),
    TambahIklan(
        title = R.string.page_title_tambah_iklan
    ),
    SellerLocationUpdate(
        title = R.string.page_title_location_picker
    ),
    TambahIklanLocationPicker(
        title = R.string.page_title_location_picker
    ),
    PilihKategori(
        title = R.string.page_title_pilih_kategori
    ),
    PilihSubKategori(
        title = R.string.page_title_pilih_sub_kategori
    ),
    UbahProfil(
        title = R.string.page_title_ubah_profil
    ),
    Ulasan(
        title = R.string.page_title_ulasan
    ),
    UbahIklan(
        title = R.string.page_title_ubah_iklan
    ),
    UbahInformasiPenjual(
        title = R.string.page_title_ubah_informasi_penjual
    ),
    PusatBantuan(
        title = R.string.page_title_pusat_bantuan
    ),
    HubungiKami(
        title = R.string.page_title_hubungi_kami
    ),
    TentangBarkosku(
        title = R.string.page_title_tentang_barkosku
    ),
}

@Composable
fun BarkoskuApp() {
    val navController = rememberNavController();
    val sessionStatus by supabase.auth.sessionStatus.collectAsState()

    var wasAuthenticated by remember { mutableStateOf(false) }
    LaunchedEffect(sessionStatus) {
        when (sessionStatus) {
            is SessionStatus.Authenticated -> wasAuthenticated = true
            is SessionStatus.NotAuthenticated -> {
                if (wasAuthenticated && (sessionStatus as SessionStatus.NotAuthenticated).isSignOut) {
                    wasAuthenticated = false
                    navController.navigate("auth") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            else -> {}
        }
    }

    BarkoskuTheme {
        when (sessionStatus) {
            is SessionStatus.Initializing -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                val startDestination =
                    if (sessionStatus is SessionStatus.Authenticated) "main" else "auth"

                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable("auth") {
                        AuthNavHost(
                            onAuthComplete = {
                                navController.navigate("main") {
                                    popUpTo("auth") { inclusive = true }
                                }
                            }
                        )
                    }

                    composable("main") {
                        MainNavHost()
                    }
                }
            }
        }
    }
}

@Composable
fun AuthNavHost(
    onAuthComplete: () -> Unit,
) {
    val navController = rememberNavController();
    val signupViewModel: SignupViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = BarkoskuScreen.Onboarding.name,
    ) {
        composable(BarkoskuScreen.Onboarding.name) {
            OnboardingScreen(
                onFinish = { navController.navigate(BarkoskuScreen.AccountSignup.name) }
            )
        }

        composable(BarkoskuScreen.AccountSignup.name) {
            AccountSignup(
                onNextButtonClick = onAuthComplete,
                onNavigateToLogin = { navController.navigate(BarkoskuScreen.Login.name) },
                viewModel = signupViewModel
            )
        }

        composable(BarkoskuScreen.Login.name) {
            LoginScreen(
                onLoginSuccess = onAuthComplete,
                onNavigateToSignup = { navController.popBackStack() },
                viewModel = signupViewModel
            )
        }

        composable(BarkoskuScreen.SellerSignup.name) {
            SellerSignupScreen(
                onNextButtonClick = { navController.navigate(BarkoskuScreen.SellerSignupLocation.name) },
                onNavigateToLocationPicker = { navController.navigate(BarkoskuScreen.LocationPicker.name) },
                viewModel = signupViewModel
            )
        }

        composable(BarkoskuScreen.SellerSignupLocation.name) {
            SellerSignupLocationScreen(
                onNextButtonClick = onAuthComplete,
                viewModel = signupViewModel
            )
        }

        composable(BarkoskuScreen.LocationPicker.name) {
            LocationPickerScreen(
                onNavigateBack = { navController.popBackStack() },
                onLocationPicked = { location, latitude, longitude ->
                    signupViewModel.onLocationPicked(
                        addressText = location.formattedAddress,
                        latitude = latitude,
                        longitude = longitude,
                        provinsi = location.provinsi,
                        kabupatenKota = location.kabupatenKota,
                        kecamatan = location.kecamatan,
                        kelurahanDesa = location.kelurahanDesa,
                    )
                    navController.popBackStack()
                }
            )
        }
    }
}

enum class AuthTopAppBarType() {
    None,
    Logo,
    PageTitle
}

@Composable
fun AuthTopAppBar(
    currentScreenTitle: Int,
    authTopAppBarType: AuthTopAppBarType,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    TopAppBar(
        title = {
            if (AuthTopAppBarType.Logo == authTopAppBarType) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier
                        .width(117.dp)
                        .height(25.dp)
                )
            } else if (AuthTopAppBarType.PageTitle == authTopAppBarType) {
                Text(
                    text = stringResource(currentScreenTitle)
                )
            }
        },
        colors = TopAppBarDefaults.mediumTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        ),
        modifier =
            if (AuthTopAppBarType.PageTitle == authTopAppBarType) {
                modifier
                    .graphicsLayer {
                    shadowElevation = 8.dp.toPx()
                    shape = RectangleShape
                    clip = false
                }
            } else {
                modifier
            },
        navigationIcon = {
            if (AuthTopAppBarType.PageTitle == authTopAppBarType && canNavigateBack) {
                IconButton(onClick = {onNavigateBack()}) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.button_back)
                    )
                }
            }
        }
    )
}

@Composable
fun MainNavHost() {
    val navController = rememberNavController();
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route;
    val coroutineScope = rememberCoroutineScope()
    val sellerUpgradeViewModel: SignupViewModel = viewModel()

    var isSeller by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        val userId = supabase.auth.currentUserOrNull()?.id
        isSeller = userId != null && supabase.from("profiles").select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<Profile>()?.isSeller == true
    }

    val context = LocalContext.current
    var resumeRouting by remember { mutableStateOf<TambahIklanRoutingContext?>(null) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val draft = TambahIklanDraftStore.load(context)
            val photosInUse = draft?.photoUris.orEmpty() + listOfNotNull(draft?.pendingCameraUri)
            deleteStaleItemPhotos(context, photosInUse, STALE_PHOTO_AGE_MILLIS)
        }
    }
    LaunchedEffect(Unit) {
        val routing = TambahIklanDraftStore.loadCameraResumeRouting(context) ?: return@LaunchedEffect
        if (!snapshotFlow { isSeller }.filterNotNull().first()) return@LaunchedEffect
        val isStillOnFreshHome = navController.currentDestination?.route == BarkoskuScreen.Home.name &&
            navController.previousBackStackEntry == null
        if (!isStillOnFreshHome) return@LaunchedEffect
        resumeRouting = routing
        navController.navigate(
            "${BarkoskuScreen.TambahIklan.name}/${Uri.encode(routing.kategoriId)}/${Uri.encode(routing.kategoriName)}"
        )
    }

    var sellerSignupOrigin by remember { mutableStateOf(BarkoskuScreen.PostAds) }

    fun navigateToPostAdsFlow() {
        coroutineScope.launch {
            if (snapshotFlow { isSeller }.filterNotNull().first()) {
                navController.navigate(BarkoskuScreen.PilihKategori.name)
            } else {
                sellerSignupOrigin = BarkoskuScreen.PostAds
                navController.navigate(BarkoskuScreen.SellerSignup.name)
            }
        }
    }

    fun navigateToMyAdsFlow() {
        coroutineScope.launch {
            if (snapshotFlow { isSeller }.filterNotNull().first()) {
                navController.navigate(BarkoskuScreen.MyAds.name) {
                    popUpTo(navController.graph.startDestinationId) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                sellerSignupOrigin = BarkoskuScreen.MyAds
                navController.navigate(BarkoskuScreen.SellerSignup.name)
            }
        }
    }

    fun navigateForNotification(notification: Notification) {
        when (notification.type) {
            NotificationType.CHAT_MESSAGE,
            NotificationType.OFFER_RECEIVED,
            NotificationType.OFFER_ACCEPTED,
            NotificationType.OFFER_DENIED,
            NotificationType.OFFER_UPDATED,
            NotificationType.OFFER_CANCELLED -> {
                notification.conversationId?.let {
                    navController.navigate("${BarkoskuScreen.SellerChat.name}/${Uri.encode(it)}")
                }
            }
            NotificationType.DISCUSSION_STARTED,
            NotificationType.DISCUSSION_REPLIED -> {
                notification.itemId?.let {
                    navController.navigate("${BarkoskuScreen.SemuaDiskusi.name}/${Uri.encode(it)}")
                }
            }
        }
    }

    var unreadNotificationCount by remember { mutableStateOf(0) }
    var bannerNotification by remember { mutableStateOf<Notification?>(null) }
    var unreadChatCount by remember { mutableStateOf(0) }

    val currentUserId = remember { supabase.auth.currentUserOrNull()?.id }
    LaunchedEffect(currentUserId) {
        val userId = currentUserId ?: return@LaunchedEffect

        unreadNotificationCount = NotificationRepository.getUnreadCount()
        unreadChatCount = ChatRepository.getConversations().count { it.isUnread }

        val channel = supabase.channel("app-badges-$userId") {}

        launch {
            channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "notifications"
                filter("user_id", FilterOperator.EQ, userId)
            }.collect { action ->
                bannerNotification = NotificationRepository.decodeRealtimeInsert(action.record)
                unreadNotificationCount = NotificationRepository.getUnreadCount()
            }
        }

        launch {
            channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                table = "notifications"
                filter("user_id", FilterOperator.EQ, userId)
            }.collect {
                unreadNotificationCount = NotificationRepository.getUnreadCount()
            }
        }

        launch {
            channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "messages"
            }.collect {
                unreadChatCount = ChatRepository.getConversations().count { it.isUnread }
            }
        }

        launch {
            channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "conversation_reads"
                filter("user_id", FilterOperator.EQ, userId)
            }.collect {
                unreadChatCount = ChatRepository.getConversations().count { it.isUnread }
            }
        }

        launch {
            channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
                table = "conversation_reads"
                filter("user_id", FilterOperator.EQ, userId)
            }.collect {
                unreadChatCount = ChatRepository.getConversations().count { it.isUnread }
            }
        }

        channel.subscribe()

        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { channel.unsubscribe() }
        }
    }

    LaunchedEffect(bannerNotification) {
        if (bannerNotification != null) {
            delay(4000)
            bannerNotification = null
        }
    }

    val screensWithBottomBar = listOf(
        BarkoskuScreen.Home.name,
        BarkoskuScreen.Chat.name,
        BarkoskuScreen.PostAds.name,
        BarkoskuScreen.MyAds.name,
        BarkoskuScreen.Account.name,
    )

    var showPostingSuccessToast by remember { mutableStateOf(false) }
    LaunchedEffect(showPostingSuccessToast) {
        if (showPostingSuccessToast) {
            delay(2500)
            showPostingSuccessToast = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                if (currentRoute in screensWithBottomBar){
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomNavItemsRepository.bottomNavItems.forEach { item ->
                            val isSelected = currentRoute == item.screen.name
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (item.screen == BarkoskuScreen.PostAds) {
                                        navigateToPostAdsFlow()
                                    } else if (item.screen == BarkoskuScreen.MyAds) {
                                        navigateToMyAdsFlow()
                                    } else {
                                        navController.navigate(item.screen.name) {
                                            popUpTo(navController.graph.startDestinationId) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.screen == BarkoskuScreen.Chat && unreadChatCount > 0) {
                                                Badge(containerColor = RedTertiary)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(item.icon),
                                            contentDescription = stringResource(item.screen.title),
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                label = {
                                    Text(text = stringResource(item.screen.title))
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = BarkoskuScreen.Home.name,
            ) {
                composable(BarkoskuScreen.Home.name) {
                    HomePageScreen(
                        innerPadding,
                        { query ->
                            navController.navigate(
                                "${BarkoskuScreen.SearchItems.name}?searchQuery=${Uri.encode(query)}"
                            )
                        },
                        { navController.navigate(BarkoskuScreen.Favourite.name)},
                        { navController.navigate(BarkoskuScreen.Notifikasi.name)},
                        unreadNotificationCount = unreadNotificationCount,
                        onCategoryClick = { category ->
                            navController.navigate(
                                "${BarkoskuScreen.SearchItems.name}?categoryId=${Uri.encode(category.id)}&categoryName=${Uri.encode(category.name)}"
                            )
                        },
                        onBannerClick = { categoryId, categoryName ->
                            navController.navigate(
                                "${BarkoskuScreen.SearchItems.name}?categoryId=${Uri.encode(categoryId)}&categoryName=${Uri.encode(categoryName)}"
                            )
                        },
                        onSellerClick = { sellerId ->
                            navController.navigate("${BarkoskuScreen.SellerProfile.name}/${Uri.encode(sellerId)}")
                        },
                        onItemClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(itemId)}")
                        },
                        onSellClick = { navigateToPostAdsFlow() },
                        isSeller = isSeller != false
                    )
                }
                composable(BarkoskuScreen.Favourite.name) {
                    FavouriteItemsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToChat = { conversationId ->
                            navController.navigate("${BarkoskuScreen.SellerChat.name}/${Uri.encode(conversationId)}")
                        },
                    )
                }
                composable(BarkoskuScreen.Notifikasi.name) {
                    NotificationScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNotificationClick = { notification -> navigateForNotification(notification) }
                    )
                }
                composable(
                    route = "${BarkoskuScreen.SearchItems.name}?categoryId={categoryId}&categoryName={categoryName}&searchQuery={searchQuery}",
                    arguments = listOf(
                        navArgument("categoryId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("categoryName") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("searchQuery") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    )
                ) { backStackEntry ->
                    SearchItemsScreen(
                        categoryId = backStackEntry.arguments?.getString("categoryId"),
                        categoryName = backStackEntry.arguments?.getString("categoryName"),
                        initialSearchQuery = backStackEntry.arguments?.getString("searchQuery"),
                        onNavigateBack = { navController.popBackStack() },
                        onItemClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(itemId)}")
                        },
                        onSellerClick = { sellerId ->
                            navController.navigate("${BarkoskuScreen.SellerProfile.name}/${Uri.encode(sellerId)}")
                        }
                    )
                }

                composable(
                    route = "${BarkoskuScreen.ItemDetail.name}/{itemId}",
                    arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val currentItemId = backStackEntry.arguments?.getString("itemId") ?: ""
                    ItemDetailScreen(
                        itemId = currentItemId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDiskusi = {
                            navController.navigate("${BarkoskuScreen.BuatDiskusi.name}/${Uri.encode(currentItemId)}")
                        },
                        onNavigateToSemuaDiskusi = {
                            navController.navigate("${BarkoskuScreen.SemuaDiskusi.name}/${Uri.encode(currentItemId)}")
                        },
                        onNavigateToChat = { conversationId ->
                            navController.navigate("${BarkoskuScreen.SellerChat.name}/${Uri.encode(conversationId)}")
                        },
                        onItemClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(itemId)}")
                        },
                        onNavigateToSellerProfile = { sellerId ->
                            navController.navigate("${BarkoskuScreen.SellerProfile.name}/${Uri.encode(sellerId)}")
                        },
                        onSearchSubmit = { query ->
                            navController.navigate(
                                "${BarkoskuScreen.SearchItems.name}?searchQuery=${Uri.encode(query)}"
                            )
                        }
                    )
                }

                composable(
                    route = "${BarkoskuScreen.BuatDiskusi.name}/{itemId}",
                    arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                ) { backStackEntry ->
                    BuatDiskusiScreen(
                        itemId = backStackEntry.arguments?.getString("itemId") ?: "",
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "${BarkoskuScreen.SemuaDiskusi.name}/{itemId}",
                    arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val currentItemId = backStackEntry.arguments?.getString("itemId") ?: ""
                    SemuaDiskusiScreen(
                        itemId = currentItemId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDiskusi = {
                            navController.navigate("${BarkoskuScreen.BuatDiskusi.name}/${Uri.encode(currentItemId)}")
                        }
                    )
                }

                composable(
                    route = "${BarkoskuScreen.SellerChat.name}/{conversationId}",
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { backStackEntry ->
                    SellerChatScreen(
                        conversationId = backStackEntry.arguments?.getString("conversationId") ?: "",
                        onNavigateBack = { navController.popBackStack() },
                        onItemClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(itemId)}")
                        },
                        onSellerProfileClick = { sellerId ->
                            navController.navigate("${BarkoskuScreen.SellerProfile.name}/${Uri.encode(sellerId)}")
                        }
                    )
                }

                composable(BarkoskuScreen.Chat.name) {
                    ChatPageScreen(
                        innerPadding,
                        onConversationClick = { conversationId ->
                            navController.navigate("${BarkoskuScreen.SellerChat.name}/${Uri.encode(conversationId)}")
                        }
                    )
                }
                composable(BarkoskuScreen.PostAds.name) {
                }
                composable(BarkoskuScreen.MyAds.name) { entry ->
                    val sellerInfoUpdated by entry.savedStateHandle
                        .getStateFlow<Boolean?>("sellerInfoUpdated", null)
                        .collectAsState()
                    MyAdsScreen(
                        innerPadding,
                        onNavigateToStatistik = { navController.navigate(BarkoskuScreen.Statistik.name) },
                        onNavigateToDaftarIklan = { navController.navigate(BarkoskuScreen.DaftarIklan.name) },
                        onNavigateToSellerProfile = {
                            supabase.auth.currentUserOrNull()?.id?.let { myUserId ->
                                navController.navigate("${BarkoskuScreen.SellerProfile.name}/${Uri.encode(myUserId)}")
                            }
                        },
                        onNavigateToUbahInformasiPenjual = {
                            navController.navigate(BarkoskuScreen.UbahInformasiPenjual.name)
                        },
                        sellerInfoUpdated = sellerInfoUpdated,
                        onSellerInfoUpdatedConsumed = { entry.savedStateHandle["sellerInfoUpdated"] = null },
                    )
                }
                composable(BarkoskuScreen.UbahInformasiPenjual.name) {
                    UbahInformasiPenjualScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onSaved = {
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("sellerInfoUpdated", true)
                            navController.popBackStack()
                        }
                    )
                }
                composable(BarkoskuScreen.Statistik.name) {
                    StatistikScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDaftarIklan = { navController.navigate(BarkoskuScreen.DaftarIklan.name) }
                    )
                }
                composable(BarkoskuScreen.DaftarIklan.name) { entry ->
                    val editedItemId by entry.savedStateHandle
                        .getStateFlow<String?>("editedItemId", null)
                        .collectAsState()
                    DaftarIklanScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onItemClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(itemId)}")
                        },
                        onEditClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.UbahIklan.name}/${Uri.encode(itemId)}")
                        },
                        onNavigateToFavourite = { navController.navigate(BarkoskuScreen.Favourite.name) },
                        editedItemId = editedItemId,
                        onEditedItemConsumed = { entry.savedStateHandle["editedItemId"] = null }
                    )
                }
                composable(
                    route = "${BarkoskuScreen.UbahIklan.name}/{itemId}",
                    arguments = listOf(navArgument("itemId") { type = NavType.StringType })
                ) { backStackEntry ->
                    UbahIklanScreen(
                        itemId = backStackEntry.arguments?.getString("itemId") ?: "",
                        onNavigateBack = { navController.popBackStack() },
                        onSaved = {
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("editedItemId", backStackEntry.arguments?.getString("itemId"))
                            navController.popBackStack()
                        }
                    )
                }
                composable(
                    route = "${BarkoskuScreen.SellerProfile.name}/{sellerId}",
                    arguments = listOf(navArgument("sellerId") { type = NavType.StringType })
                ) { backStackEntry ->
                    SellerProfileScreen(
                        sellerId = backStackEntry.arguments?.getString("sellerId") ?: "",
                        onNavigateBack = { navController.popBackStack() },
                        onDaftarkanIklan = { navigateToPostAdsFlow() },
                        onItemClick = { itemId ->
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(itemId)}")
                        },
                        onNavigateToChat = { conversationId ->
                            navController.navigate("${BarkoskuScreen.SellerChat.name}/${Uri.encode(conversationId)}")
                        },
                    )
                }
                composable(BarkoskuScreen.SellerSignup.name) {
                    SellerSignupScreen(
                        viewModel = sellerUpgradeViewModel,
                        onNextButtonClick = { navController.navigate(BarkoskuScreen.SellerSignupLocation.name) },
                        onNavigateToLocationPicker = { navController.navigate(BarkoskuScreen.LocationPicker.name) }
                    )
                }
                composable(BarkoskuScreen.SellerSignupLocation.name) {
                    SellerSignupLocationScreen(
                        viewModel = sellerUpgradeViewModel,
                        onNextButtonClick = {
                            isSeller = true
                            val destination = if (sellerSignupOrigin == BarkoskuScreen.MyAds) {
                                BarkoskuScreen.MyAds.name
                            } else {
                                BarkoskuScreen.PilihKategori.name
                            }
                            navController.navigate(destination) {
                                popUpTo(BarkoskuScreen.SellerSignup.name) { inclusive = true }
                            }
                        }
                    )
                }
                composable(BarkoskuScreen.LocationPicker.name) {
                    LocationPickerScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onLocationPicked = { location, latitude, longitude ->
                            sellerUpgradeViewModel.onLocationPicked(
                                addressText = location.formattedAddress,
                                latitude = latitude,
                                longitude = longitude,
                                provinsi = location.provinsi,
                                kabupatenKota = location.kabupatenKota,
                                kecamatan = location.kecamatan,
                                kelurahanDesa = location.kelurahanDesa,
                            )
                            navController.popBackStack()
                        }
                    )
                }
                composable(BarkoskuScreen.SellerLocationUpdate.name) {
                    val scope = rememberCoroutineScope()
                    LocationPickerScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onLocationPicked = { location, latitude, longitude ->
                            scope.launch {
                                try {
                                    val userId = supabase.auth.currentUserOrNull()?.id
                                    if (userId != null) {
                                        supabase.from("seller_profiles").update(
                                            SellerProfileLocationUpdate(
                                                addressText = location.formattedAddress,
                                                kelurahanDesaId = location.kelurahanDesa?.id,
                                                latitude = latitude,
                                                longitude = longitude,
                                            )
                                        ) {
                                            filter { eq("id", userId) }
                                        }
                                    }
                                } catch (_: Exception) {
                                }
                                navController.popBackStack()
                            }
                        }
                    )
                }
                composable(BarkoskuScreen.TambahIklanLocationPicker.name) {
                    LocationPickerScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onLocationPicked = { location, latitude, longitude ->
                            navController.previousBackStackEntry?.savedStateHandle
                                ?.set("adAddressText", location.formattedAddress)
                            navController.previousBackStackEntry?.savedStateHandle
                                ?.set("adKelurahanDesaId", location.kelurahanDesa?.id)
                            navController.previousBackStackEntry?.savedStateHandle
                                ?.set("adLatitude", latitude)
                            navController.previousBackStackEntry?.savedStateHandle
                                ?.set("adLongitude", longitude)
                            navController.popBackStack()
                        }
                    )
                }
                composable(
                    route = "${BarkoskuScreen.PilihKategori.name}?returnToTambahIklan={returnToTambahIklan}",
                    arguments = listOf(
                        navArgument("returnToTambahIklan") {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    )
                ) { backStackEntry ->
                    val returnToTambahIklan = backStackEntry.arguments?.getBoolean("returnToTambahIklan") ?: false
                    PilihKategoriScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onCategorySelected = { kategori ->
                            if (returnToTambahIklan) {
                                navController.previousBackStackEntry?.savedStateHandle?.set("kategoriId", kategori.id)
                                navController.previousBackStackEntry?.savedStateHandle?.set("kategoriName", kategori.name)
                                navController.previousBackStackEntry?.savedStateHandle?.set("subKategoriId", "")
                                navController.previousBackStackEntry?.savedStateHandle?.set("subKategoriName", "")
                                navController.popBackStack()
                            } else {
                                navController.navigate(
                                    "${BarkoskuScreen.TambahIklan.name}/${Uri.encode(kategori.id)}/${Uri.encode(kategori.name)}"
                                ) {
                                    popUpTo(BarkoskuScreen.PilihKategori.name) { inclusive = true }
                                }
                            }
                        }
                    )
                }
                composable(
                    route = "${BarkoskuScreen.TambahIklan.name}/{kategoriId}/{kategoriName}",
                    arguments = listOf(
                        navArgument("kategoriId") { type = NavType.StringType },
                        navArgument("kategoriName") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    LaunchedEffect(backStackEntry.id) {
                        resumeRouting?.let { routing ->
                            with(backStackEntry.savedStateHandle) {
                                set("subKategoriId", routing.subKategoriId)
                                set("subKategoriName", routing.subKategoriName)
                                routing.adAddressText?.let { set("adAddressText", it) }
                                routing.adKelurahanDesaId?.let { set("adKelurahanDesaId", it) }
                                routing.adLatitude?.let { set("adLatitude", it) }
                                routing.adLongitude?.let { set("adLongitude", it) }
                            }
                            resumeRouting = null
                        }
                    }
                    val initialKategoriId = backStackEntry.arguments?.getString("kategoriId") ?: ""
                    val initialKategoriName = backStackEntry.arguments?.getString("kategoriName") ?: ""
                    val selectedKategoriId by backStackEntry.savedStateHandle
                        .getStateFlow("kategoriId", initialKategoriId)
                        .collectAsState()
                    val selectedKategoriName by backStackEntry.savedStateHandle
                        .getStateFlow("kategoriName", initialKategoriName)
                        .collectAsState()
                    val selectedSubKategoriId by backStackEntry.savedStateHandle
                        .getStateFlow("subKategoriId", "")
                        .collectAsState()
                    val selectedSubKategoriName by backStackEntry.savedStateHandle
                        .getStateFlow("subKategoriName", "")
                        .collectAsState()
                    val adAddressText by backStackEntry.savedStateHandle
                        .getStateFlow<String?>("adAddressText", null)
                        .collectAsState()
                    val adKelurahanDesaId by backStackEntry.savedStateHandle
                        .getStateFlow<String?>("adKelurahanDesaId", null)
                        .collectAsState()
                    val adLatitude by backStackEntry.savedStateHandle
                        .getStateFlow<Double?>("adLatitude", null)
                        .collectAsState()
                    val adLongitude by backStackEntry.savedStateHandle
                        .getStateFlow<Double?>("adLongitude", null)
                        .collectAsState()
                    TambahIklanScreen(
                        onNavigateBack = { navController.popBackStack() },
                        selectedKategoriId = selectedKategoriId,
                        selectedKategoriName = selectedKategoriName,
                        selectedSubKategoriId = selectedSubKategoriId,
                        selectedSubKategoriName = selectedSubKategoriName,
                        adAddressText = adAddressText,
                        adKelurahanDesaId = adKelurahanDesaId,
                        adLatitude = adLatitude,
                        adLongitude = adLongitude,
                        onNavigateToKategori = {
                            navController.navigate("${BarkoskuScreen.PilihKategori.name}?returnToTambahIklan=true")
                        },
                        onNavigateToSubKategori = {
                            navController.navigate(
                                "${BarkoskuScreen.PilihSubKategori.name}/${Uri.encode(selectedKategoriId)}"
                            )
                        },
                        onNavigateToLocationSetup = {
                            navController.navigate(BarkoskuScreen.SellerLocationUpdate.name)
                        },
                        onNavigateToAdLocationPicker = {
                            navController.navigate(BarkoskuScreen.TambahIklanLocationPicker.name)
                        },
                        onPostIklan = { newItemId ->
                            showPostingSuccessToast = true
                            navController.navigate("${BarkoskuScreen.ItemDetail.name}/${Uri.encode(newItemId)}") {
                                popUpTo(BarkoskuScreen.Home.name)
                            }
                        }
                    )
                }
                composable(
                    route = "${BarkoskuScreen.PilihSubKategori.name}/{kategoriId}",
                    arguments = listOf(navArgument("kategoriId") { type = NavType.StringType })
                ) { backStackEntry ->
                    PilihSubKategoriScreen(
                        kategoriId = backStackEntry.arguments?.getString("kategoriId") ?: "",
                        onNavigateBack = { navController.popBackStack() },
                        onSubKategoriSelected = { subKategori ->
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("subKategoriId", subKategori.id)
                            navController.previousBackStackEntry
                                ?.savedStateHandle
                                ?.set("subKategoriName", subKategori.name)
                            navController.popBackStack()
                        }
                    )
                }
                composable(BarkoskuScreen.Account.name) {
                    AccountScreen(
                        innerPadding,
                        onNavigateToFavorite = { navController.navigate(BarkoskuScreen.Favourite.name) },
                        onNavigateToUbahProfil = { navController.navigate(BarkoskuScreen.UbahProfil.name) },
                        onNavigateToUlasan = { navController.navigate(BarkoskuScreen.Ulasan.name) },
                        onNavigateToPusatBantuan = { navController.navigate(BarkoskuScreen.PusatBantuan.name) },
                        onNavigateToHubungiKami = { navController.navigate(BarkoskuScreen.HubungiKami.name) },
                        onNavigateToTentangBarkosku = { navController.navigate(BarkoskuScreen.TentangBarkosku.name) },
                        onSignOut = {
                            TambahIklanDraftStore.clear(context)
                            clearItemPhotos(context)
                            coroutineScope.launch { supabase.auth.signOut() }
                        }
                    )
                }
                composable(BarkoskuScreen.UbahProfil.name) {
                    UbahProfilScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable(BarkoskuScreen.Ulasan.name) {
                    UlasanScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable(BarkoskuScreen.PusatBantuan.name) {
                    PusatBantuanScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable(BarkoskuScreen.HubungiKami.name) {
                    HubungiKamiScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable(BarkoskuScreen.TentangBarkosku.name) {
                    TentangBarkoskuScreen(onNavigateBack = { navController.popBackStack() })
                }
            }
        }

        if (showPostingSuccessToast) {
            SuccessToast(
                message = "Iklan berhasil diposting",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            )
        }

        bannerNotification?.let { notification ->
            NotificationBanner(
                notification = notification,
                onClick = {
                    bannerNotification = null
                    coroutineScope.launch { NotificationRepository.markAsRead(notification.id) }
                    navigateForNotification(notification)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}