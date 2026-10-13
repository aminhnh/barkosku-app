package com.barkosku.app.model

import com.barkosku.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class ItemViewInsert(
    @SerialName("user_id") val userId: String,
    @SerialName("item_id") val itemId: String,
    val source: String? = null,
)

@Serializable
private data class ItemShareInsert(
    @SerialName("user_id") val userId: String,
    @SerialName("item_id") val itemId: String,
)

@Serializable
private data class SearchEventInsert(
    @SerialName("user_id") val userId: String,
    @SerialName("query_text") val queryText: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    val conditions: List<ItemCondition>? = null,
    @SerialName("min_price") val minPrice: Long? = null,
    @SerialName("max_price") val maxPrice: Long? = null,
    @SerialName("sort_by") val sortBy: String? = null,
    @SerialName("radius_km") val radiusKm: Double? = null,
    @SerialName("user_lat") val userLat: Double? = null,
    @SerialName("user_lng") val userLng: Double? = null,
    @SerialName("result_count") val resultCount: Int? = null,
)

object ActivityRepository {

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val loggedItemIds = ConcurrentHashMap.newKeySet<String>()

    fun logItemView(itemId: String, source: String? = null) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        if (!loggedItemIds.add(itemId)) return
        repositoryScope.launch {
            try {
                supabase.from("item_views").insert(
                    ItemViewInsert(userId = userId, itemId = itemId, source = source)
                )
            } catch (e: Exception) {
                loggedItemIds.remove(itemId)
            }
        }
    }

    fun logItemShare(itemId: String) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        repositoryScope.launch {
            try {
                supabase.from("item_shares").insert(
                    ItemShareInsert(userId = userId, itemId = itemId)
                )
            } catch (_: Exception) {
            }
        }
    }

    fun logSearch(
        queryText: String?,
        categoryId: String?,
        conditions: Set<ItemCondition>,
        minPrice: Long?,
        maxPrice: Long?,
        sortBy: SortOption,
        radiusKm: Double?,
        userLat: Double?,
        userLng: Double?,
        resultCount: Int,
    ) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        repositoryScope.launch {
            try {
                supabase.from("search_events").insert(
                    SearchEventInsert(
                        userId = userId,
                        queryText = queryText,
                        categoryId = categoryId,
                        conditions = conditions.takeIf { it.isNotEmpty() }?.toList(),
                        minPrice = minPrice,
                        maxPrice = maxPrice,
                        sortBy = sortBy.name,
                        radiusKm = radiusKm,
                        userLat = userLat,
                        userLng = userLng,
                        resultCount = resultCount,
                    )
                )
            } catch (_: Exception) {
            }
        }
    }
}
