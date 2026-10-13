package com.barkosku.app.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import com.barkosku.app.R
import com.barkosku.app.screen.BarkoskuScreen

object BottomNavItemsRepository {
    val bottomNavItems = listOf(
        BottomNavItem(
            screen = BarkoskuScreen.Home,
            icon = R.drawable.home,
        ),
        BottomNavItem(
            screen = BarkoskuScreen.Chat,
            icon = R.drawable.chat,
        ),
        BottomNavItem(
            screen = BarkoskuScreen.PostAds,
            icon = R.drawable.camera,
        ),
        BottomNavItem(
            screen = BarkoskuScreen.MyAds,
            icon = R.drawable.ads,
        ),
        BottomNavItem(
            screen = BarkoskuScreen.Account,
            icon = R.drawable.account,
        ),
    )
}