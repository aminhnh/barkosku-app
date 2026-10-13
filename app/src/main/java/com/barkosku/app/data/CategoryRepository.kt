package com.barkosku.app.data

import com.barkosku.app.R
import com.barkosku.app.model.Category
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

val categoryIconRes = mapOf(
    "category1" to R.drawable.category1,
    "category2" to R.drawable.category2,
    "category3" to R.drawable.category3,
    "category4" to R.drawable.category4,
    "category5" to R.drawable.category5,
    "category6" to R.drawable.category6,
    "category7" to R.drawable.category7,
    "category8" to R.drawable.category8,
    "category9" to R.drawable.category9,
    "category10" to R.drawable.category10,
    "category11" to R.drawable.category11,
    "category12" to R.drawable.category12,
    "category13" to R.drawable.category13,
    "category14" to R.drawable.category14,
    "category15" to R.drawable.category15,
    "category_lainnya" to R.drawable.category_lainnya,
)

object CategoryRepository {

    private val cache = mutableMapOf<String?, List<Category>>()
    private val parentCache = mutableMapOf<String, String?>()

    suspend fun getParentId(categoryId: String): String? {
        if (categoryId in parentCache) return parentCache[categoryId]
        val parentId = supabase.from("categories").select {
            filter { eq("id", categoryId) }
        }.decodeSingleOrNull<Category>()?.parentId
        parentCache[categoryId] = parentId
        return parentId
    }

    suspend fun getCategories(parentId: String?): List<Category> {
        cache[parentId]?.let { return it }
        val categories = supabase.from("categories").select {
            filter {
                if (parentId != null) {
                    eq("parent_id", parentId)
                } else {
                    exact("parent_id", null)
                }
            }
            order("sort_order", Order.ASCENDING)
        }.decodeList<Category>()
        cache[parentId] = categories
        return categories
    }
}
