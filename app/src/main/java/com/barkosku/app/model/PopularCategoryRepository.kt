package com.barkosku.app.model

import com.barkosku.app.R

object PopularCategoryRepository {

    val popularCategories = listOf(
        PopularCategory(
            R.string.popular_title_1,
            R.drawable.popular1,
            categoryId = "acc8aed9-0f12-4e97-9fab-195c4ced149c",
        ),
        PopularCategory(
            R.string.popular_title_2,
            R.drawable.popular2,
            categoryId = "917d729d-d43a-47dc-8b07-9c13ab9f714c",
        ),
        PopularCategory(
            R.string.popular_title_3,
            R.drawable.popular3,
            categoryId = "6d3ae0aa-aa7d-4620-b5e8-b7240435c9b8",
        ),
    )
}