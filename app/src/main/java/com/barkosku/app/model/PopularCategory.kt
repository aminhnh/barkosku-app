package com.barkosku.app.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class PopularCategory(
    @StringRes val name: Int,
    @DrawableRes val imageRes: Int,
    val categoryId: String,
)
