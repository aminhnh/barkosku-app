package com.barkosku.app.model

import com.barkosku.app.R

object OnboardingPageRepository {
    val onboardingPages = listOf(
        OnboardingPage(
            title = R.string.onboarding_title_1,
            subTitle = R.string.onboarding_subtitle_1,
            imageRes = R.drawable.onboarding1,
        ),
        OnboardingPage(
            title = R.string.onboarding_title_2,
            subTitle = R.string.onboarding_subtitle_2,
            imageRes = R.drawable.onboarding2,
        ),
        OnboardingPage(
            title = R.string.onboarding_title_3,
            subTitle = R.string.onboarding_subtitle_3,
            imageRes = R.drawable.onboarding3,
        )
    )
}