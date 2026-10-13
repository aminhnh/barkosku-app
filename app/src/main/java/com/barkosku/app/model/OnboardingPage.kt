package com.barkosku.app.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class OnboardingPage(
    @StringRes val title: Int,
    @StringRes val subTitle: Int,
    @DrawableRes val imageRes: Int
)