package com.barkosku.app.model

import androidx.compose.ui.graphics.vector.ImageVector
import com.barkosku.app.screen.BarkoskuScreen

data class BottomNavItem(
    val screen: BarkoskuScreen,
    val icon: Int,
)