package com.barkosku.app.model

import com.barkosku.app.R
import com.barkosku.app.data.CategoryRepository
import com.barkosku.app.data.RegionRepository
import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDbValue
import com.barkosku.app.data.toDisplayCase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class ItemListingRow(
    val id: String,
    val title: String,
    val price: Long,
    val stock: Int = 1,
    val condition: ItemCondition,
    val status: String = "active",
    @SerialName("seller_id") val sellerId: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("item_photos") val photos: List<ItemPhotoRow> = emptyList(),
    val regions: RegionNameRow? = null,
) {
    fun toUsedItem(): UsedItem {
        val cover = photos.firstOrNull { it.isCover } ?: photos.firstOrNull()
        return UsedItem(
            name = title,
            imageRes = R.drawable.item1,
            city = regions?.name?.toDisplayCase() ?: "",
            condition = condition,
            price = formatRupiah(price),
            id = id,
            photoUrl = cover?.photoUrl,
            sellerId = sellerId,
            categoryId = categoryId,
            createdAt = createdAt,
            latitude = latitude,
            longitude = longitude,
            priceValue = price,
            stock = stock,
            isSold = status == "sold",
        )
    }
}

@Serializable
private data class ItemStatusUpdate(val status: String)

@Serializable
private data class ItemViewCountRow(
    @SerialName("item_id") val itemId: String,
    @SerialName("view_count") val viewCount: Long,
)

@Serializable
private data class ItemFavoriteCountRow(
    @SerialName("item_id") val itemId: String,
    @SerialName("favorite_count") val favoriteCount: Long,
)

@Serializable
private data class ItemShareCountRow(
    @SerialName("item_id") val itemId: String,
    @SerialName("share_count") val shareCount: Long,
)

@Serializable
private data class FavouriteIdRow(@SerialName("item_id") val itemId: String)

@Serializable
private data class FavouriteInsert(
    @SerialName("user_id") val userId: String,
    @SerialName("item_id") val itemId: String,
)

@Serializable
private data class FavouriteItemRow(val items: ItemListingRow? = null)

@Serializable
private data class SellerFollowIdRow(@SerialName("seller_id") val sellerId: String)

@Serializable
private data class SellerFollowInsert(
    @SerialName("follower_id") val followerId: String,
    @SerialName("seller_id") val sellerId: String,
)

@Serializable
private data class ItemPhotoRow(
    @SerialName("photo_url") val photoUrl: String,
    @SerialName("is_cover") val isCover: Boolean,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

@Serializable
private data class RegionNameRow(val id: String? = null, val name: String)

@Serializable
private data class ItemsNearParams(
    @SerialName("user_lat") val userLat: Double,
    @SerialName("user_lng") val userLng: Double,
    @SerialName("radius_km") val radiusKm: Double? = null,
)

@Serializable
private data class ItemDistanceRow(
    @SerialName("item_id") val itemId: String,
    @SerialName("distance_km") val distanceKm: Double,
)

@Serializable
private data class RecommendedItemsParams(
    @SerialName("p_rail_type") val railType: String,
    @SerialName("p_user_id") val userId: String? = null,
    @SerialName("p_limit") val limit: Int = 20,
)

@Serializable
private data class RecommendedItemRow(
    @SerialName("item_id") val itemId: String,
    val score: Double,
    val rank: Int,
)

@Serializable
private data class NearbySellerParams(
    @SerialName("user_lat") val userLat: Double,
    @SerialName("user_lng") val userLng: Double,
    @SerialName("radius_km") val radiusKm: Double? = null,
)

@Serializable
private data class SellerDistanceRow(
    @SerialName("seller_id") val sellerId: String,
    @SerialName("distance_km") val distanceKm: Double,
)

@Serializable
private data class RecommendedSellerRow(
    val id: String,
    @SerialName("shop_name") val shopName: String,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("logo_url") val logoUrl: String? = null,
    val regions: RegionNameRow? = null,
) {
    fun toRecommendedSeller() = RecommendedSeller(
        id = id,
        shopName = shopName,
        isVerified = isVerified,
        logoUrl = logoUrl,
        cityName = regions?.name?.toDisplayCase(),
    )
}

data class RecommendedSeller(
    val id: String,
    val shopName: String,
    val isVerified: Boolean,
    val logoUrl: String?,
    val cityName: String?,
)

@Serializable
private data class FavoriteSellerIdRow(
    @SerialName("item_id") val itemId: String,
    val items: SellerIdOnlyRow? = null,
)

@Serializable
private data class SellerIdOnlyRow(@SerialName("seller_id") val sellerId: String)

@Serializable
private data class CategoryNameRow(val name: String)

@Serializable
private data class SellerSummaryRow(
    @SerialName("shop_name") val shopName: String,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
)

@Serializable
private data class ItemDetailRow(
    val id: String,
    @SerialName("seller_id") val sellerId: String,
    @SerialName("category_id") val categoryId: String,
    val title: String,
    val description: String? = null,
    val price: Long,
    @SerialName("max_offer") val maxOffer: Long? = null,
    @SerialName("is_negotiable") val isNegotiable: Boolean = false,
    val stock: Int,
    val condition: ItemCondition,
    val status: String = "active",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("item_photos") val photos: List<ItemPhotoRow> = emptyList(),
    val categories: CategoryNameRow? = null,
    val regions: RegionNameRow? = null,
    @SerialName("seller_profiles") val seller: SellerSummaryRow? = null,
) {
    fun toItemDetail(provinceName: String?): ItemDetail {
        val cover = photos.firstOrNull { it.isCover } ?: photos.firstOrNull()
        return ItemDetail(
            id = id,
            sellerId = sellerId,
            categoryId = categoryId,
            title = title,
            description = description,
            price = price,
            maxOffer = maxOffer,
            isNegotiable = isNegotiable,
            stock = stock,
            condition = condition,
            createdAt = createdAt,
            photoUrl = cover?.photoUrl,
            photoUrls = photos.sortedBy { it.sortOrder }.map { it.photoUrl },
            categoryName = categories?.name,
            cityName = regions?.name?.toDisplayCase(),
            provinceName = provinceName,
            sellerShopName = seller?.shopName ?: "",
            sellerIsVerified = seller?.isVerified ?: false,
            sellerJoinedAt = seller?.createdAt,
            sellerLogoUrl = seller?.logoUrl,
            isSold = status == "sold",
        )
    }
}

data class ItemDetail(
    val id: String,
    val sellerId: String,
    val categoryId: String,
    val title: String,
    val description: String?,
    val price: Long,
    val maxOffer: Long?,
    val isNegotiable: Boolean,
    val stock: Int,
    val condition: ItemCondition,
    val createdAt: String?,
    val photoUrl: String?,
    val photoUrls: List<String> = emptyList(),
    val categoryName: String?,
    val cityName: String?,
    val provinceName: String?,
    val sellerShopName: String,
    val sellerIsVerified: Boolean,
    val sellerJoinedAt: String?,
    val sellerLogoUrl: String? = null,
    val isSold: Boolean = false,
)

@Serializable
private data class ItemEditRow(
    val id: String,
    val title: String,
    val description: String? = null,
    val price: Long,
    @SerialName("max_offer") val maxOffer: Long? = null,
    @SerialName("item_photos") val photos: List<ItemPhotoRow> = emptyList(),
) {
    fun toItemEditData(): ItemEditData = ItemEditData(
        id = id,
        title = title,
        description = description,
        price = price,
        maxOffer = maxOffer,
        photoUrls = photos.sortedBy { it.sortOrder }.map { it.photoUrl },
    )
}

data class ItemEditData(
    val id: String,
    val title: String,
    val description: String?,
    val price: Long,
    val maxOffer: Long?,
    val photoUrls: List<String>,
)

enum class SortOption(val label: String) {
    RELEVAN("Paling relevan"),
    TERBARU("Terbaru"),
    TERDEKAT("Terdekat"),
    TERMURAH("Paling murah"),
}

object ItemRepository {

    const val NEARBY_RADIUS_KM = 10.0

    private val _favouriteItemIds = MutableStateFlow<Set<String>>(emptySet())
    val favouriteItemIds: StateFlow<Set<String>> = _favouriteItemIds.asStateFlow()

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun refreshFavourites() {
        val userId = supabase.auth.currentUserOrNull()?.id
        if (userId == null) {
            _favouriteItemIds.value = emptySet()
            return
        }
        val rows = supabase.from("favorites").select(Columns.raw("item_id")) {
            filter { eq("user_id", userId) }
        }.decodeList<FavouriteIdRow>()
        _favouriteItemIds.value = rows.map { it.itemId }.toSet()
    }

    fun toggleFavourite(itemId: String) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val wasFavourite = itemId in _favouriteItemIds.value
        _favouriteItemIds.value = if (wasFavourite) {
            _favouriteItemIds.value - itemId
        } else {
            _favouriteItemIds.value + itemId
        }
        repositoryScope.launch {
            try {
                if (wasFavourite) {
                    supabase.from("favorites").delete {
                        filter {
                            eq("user_id", userId)
                            eq("item_id", itemId)
                        }
                    }
                } else {
                    supabase.from("favorites").insert(FavouriteInsert(userId = userId, itemId = itemId))
                }
            } catch (e: Exception) {
                _favouriteItemIds.value = if (wasFavourite) {
                    _favouriteItemIds.value + itemId
                } else {
                    _favouriteItemIds.value - itemId
                }
            }
        }
    }

    suspend fun getFavouriteItems(): List<UsedItem> {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        val rows = supabase.from("favorites").select(
            Columns.raw(
                "items(id, title, price, stock, condition, status, seller_id, category_id, created_at, " +
                    "latitude, longitude, item_photos(photo_url, is_cover), regions(name))"
            )
        ) {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<FavouriteItemRow>()
        _favouriteItemIds.value = rows.mapNotNull { it.items?.id }.toSet()
        return rows.mapNotNull { it.items?.toUsedItem() }
    }

    private val _followedSellerIds = MutableStateFlow<Set<String>>(emptySet())
    val followedSellerIds: StateFlow<Set<String>> = _followedSellerIds.asStateFlow()

    suspend fun refreshFollowedSellers() {
        val userId = supabase.auth.currentUserOrNull()?.id
        if (userId == null) {
            _followedSellerIds.value = emptySet()
            return
        }
        val rows = supabase.from("seller_follows").select(Columns.raw("seller_id")) {
            filter { eq("follower_id", userId) }
        }.decodeList<SellerFollowIdRow>()
        _followedSellerIds.value = rows.map { it.sellerId }.toSet()
    }

    fun toggleFollowSeller(sellerId: String) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        val wasFollowing = sellerId in _followedSellerIds.value
        _followedSellerIds.value = if (wasFollowing) {
            _followedSellerIds.value - sellerId
        } else {
            _followedSellerIds.value + sellerId
        }
        repositoryScope.launch {
            try {
                if (wasFollowing) {
                    supabase.from("seller_follows").delete {
                        filter {
                            eq("follower_id", userId)
                            eq("seller_id", sellerId)
                        }
                    }
                } else {
                    supabase.from("seller_follows").insert(
                        SellerFollowInsert(followerId = userId, sellerId = sellerId)
                    )
                }
            } catch (e: Exception) {
                _followedSellerIds.value = if (wasFollowing) {
                    _followedSellerIds.value + sellerId
                } else {
                    _followedSellerIds.value - sellerId
                }
            }
        }
    }

    suspend fun getItems(
        categoryId: String? = null,
        searchQuery: String? = null,
        conditions: Set<ItemCondition> = emptySet(),
        minPrice: Long? = null,
        maxPrice: Long? = null,
        sortBy: SortOption = SortOption.RELEVAN,
        userLat: Double? = null,
        userLng: Double? = null,
        radiusKm: Double? = null,
    ): List<UsedItem> {
        val categoryIds = categoryId?.let { id ->
            val children = CategoryRepository.getCategories(parentId = id)
            if (children.isEmpty()) listOf(id) else children.map { it.id }
        }
        val items = supabase.from("items").select(
            Columns.raw("id, title, price, stock, condition, seller_id, item_photos(photo_url, is_cover), regions(name)")
        ) {
            filter {
                eq("status", "active")
                if (categoryIds != null) isIn("category_id", categoryIds)
                if (!searchQuery.isNullOrBlank()) ilike("title", "%$searchQuery%")
                if (conditions.isNotEmpty()) isIn("condition", conditions.map { it.toDbValue() })
                if (minPrice != null) gte("price", minPrice)
                if (maxPrice != null) lte("price", maxPrice)
            }
            if (sortBy == SortOption.TERMURAH) {
                order("price", Order.ASCENDING)
            } else {
                order("created_at", Order.DESCENDING)
            }
        }.decodeList<ItemListingRow>().map { it.toUsedItem() }.let { newestFirst ->
            if (sortBy != SortOption.RELEVAN) return@let newestFirst
            val rankMap = getPersonalizedRankMap(limit = 500)
            if (rankMap.isEmpty()) newestFirst else newestFirst.sortedBy { rankMap[it.id] ?: Int.MAX_VALUE }
        }

        val needsDistanceLookup = (sortBy == SortOption.TERDEKAT || radiusKm != null) &&
            userLat != null && userLng != null
        if (!needsDistanceLookup) return items

        val distanceRank = supabase.postgrest.rpc(
            "items_near",
            ItemsNearParams(userLat = userLat, userLng = userLng, radiusKm = radiusKm)
        ).decodeList<ItemDistanceRow>()
            .mapIndexed { index, row -> row.itemId to index }
            .toMap()

        val withinRadius = if (radiusKm != null) items.filter { distanceRank.containsKey(it.id) } else items
        return if (sortBy == SortOption.TERDEKAT) {
            withinRadius.sortedBy { distanceRank[it.id] ?: Int.MAX_VALUE }
        } else {
            withinRadius
        }
    }

    suspend fun getItemDetail(itemId: String): ItemDetail? {
        val row = supabase.from("items").select(
            Columns.raw(
                "id, seller_id, category_id, title, description, price, max_offer, is_negotiable, " +
                    "stock, condition, status, created_at, item_photos(photo_url, is_cover, sort_order), categories(name), " +
                    "regions(id, name), seller_profiles(shop_name, is_verified, created_at, logo_url)"
            )
        ) {
            filter {
                eq("id", itemId)
                isIn("status", listOf("active", "sold"))
            }
        }.decodeSingleOrNull<ItemDetailRow>() ?: return null

        val provinceName = row.regions?.id?.let { RegionRepository.getProvinceName(it) }
        return row.toItemDetail(provinceName)
    }

    suspend fun getItemForEdit(itemId: String): ItemEditData? {
        return supabase.from("items").select(
            Columns.raw("id, title, description, price, max_offer, item_photos(photo_url, is_cover, sort_order)")
        ) {
            filter { eq("id", itemId) }
        }.decodeSingleOrNull<ItemEditRow>()?.toItemEditData()
    }

    suspend fun getItemsBySeller(sellerId: String, excludeItemId: String? = null, limit: Int = 10): List<UsedItem> {
        return supabase.from("items").select(
            Columns.raw("id, title, price, stock, condition, item_photos(photo_url, is_cover), regions(name)")
        ) {
            filter {
                eq("status", "active")
                eq("seller_id", sellerId)
                if (excludeItemId != null) neq("id", excludeItemId)
            }
            order("created_at", Order.DESCENDING)
            limit(limit.toLong())
        }.decodeList<ItemListingRow>().map { it.toUsedItem() }
    }

    suspend fun getSellerProfile(sellerId: String): SellerProfile? {
        return supabase.from("seller_profiles").select {
            filter { eq("id", sellerId) }
        }.decodeSingleOrNull<SellerProfile>()
    }

    suspend fun getItemsNearby(
        userLat: Double,
        userLng: Double,
        limit: Int = 10,
        radiusKm: Double = NEARBY_RADIUS_KM,
    ): List<UsedItem> {
        val currentUserId = supabase.auth.currentUserOrNull()?.id
        return getItems(sortBy = SortOption.TERDEKAT, userLat = userLat, userLng = userLng, radiusKm = radiusKm)
            .filter { it.sellerId != currentUserId }
            .take(limit)
    }

    suspend fun getSimilarItems(
        detail: ItemDetail,
        userLat: Double?,
        userLng: Double?,
        limit: Int = 10,
    ): List<UsedItem> {
        val currentUserId = supabase.auth.currentUserOrNull()?.id
        val radiusKm = if (userLat != null && userLng != null) NEARBY_RADIUS_KM else null
        // Demo data lists the same product in several cities; hide those copies too.
        fun isAlternative(item: UsedItem) = item.id != detail.id &&
            item.sellerId != currentUserId &&
            !(item.name == detail.title && item.priceValue == detail.price)

        suspend fun candidates(categoryId: String) = getItems(
            categoryId = categoryId, userLat = userLat, userLng = userLng, radiusKm = radiusKm
        ).filter(::isAlternative)

        val sameSubcategory = candidates(detail.categoryId)
        if (sameSubcategory.size >= limit) return sameSubcategory.take(limit)

        val parentId = CategoryRepository.getParentId(detail.categoryId) ?: return sameSubcategory
        val shownIds = sameSubcategory.mapNotNull { it.id }.toSet()
        val sameCategory = candidates(parentId).filter { it.id !in shownIds }
        return (sameSubcategory + sameCategory).take(limit)
    }

    private suspend fun getPersonalizedRankMap(limit: Int = 20): Map<String, Int> {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return emptyMap()
        return supabase.postgrest.rpc(
            "recommended_items_for",
            RecommendedItemsParams(railType = "personalized", userId = userId, limit = limit)
        ).decodeList<RecommendedItemRow>().associate { it.itemId to it.rank }
    }

    suspend fun getRecommendedItems(limit: Int = 10): List<UsedItem> {
        val rankMap = getPersonalizedRankMap(limit)
        if (rankMap.isEmpty()) return emptyList()

        val orderedIds = rankMap.entries.sortedBy { it.value }.map { it.key }
        val itemsById = supabase.from("items").select(
            Columns.raw("id, title, price, stock, condition, item_photos(photo_url, is_cover), regions(name)")
        ) {
            filter {
                eq("status", "active")
                isIn("id", orderedIds)
            }
        }.decodeList<ItemListingRow>().associateBy { it.id }

        return orderedIds.mapNotNull { itemsById[it]?.toUsedItem() }
    }

    suspend fun getFavoriteSellerItems(limit: Int = 10): List<UsedItem> {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        val favoriteSellerRows = supabase.from("favorites").select(
            Columns.raw("item_id, items(seller_id)")
        ) {
            filter { eq("user_id", userId) }
        }.decodeList<FavoriteSellerIdRow>()

        val sellerIds = favoriteSellerRows.mapNotNull { it.items?.sellerId }.distinct()
        if (sellerIds.isEmpty()) return emptyList()

        return supabase.from("items").select(
            Columns.raw("id, title, price, stock, condition, item_photos(photo_url, is_cover), regions(name)")
        ) {
            filter {
                eq("status", "active")
                isIn("seller_id", sellerIds)
            }
            order("created_at", Order.DESCENDING)
            limit(limit.toLong())
        }.decodeList<ItemListingRow>().map { it.toUsedItem() }
    }

    suspend fun getNearbySellers(
        userLat: Double,
        userLng: Double,
        limit: Int = 10,
        radiusKm: Double = NEARBY_RADIUS_KM,
    ): List<RecommendedSeller> {
        val currentUserId = supabase.auth.currentUserOrNull()?.id
        val ranked = supabase.postgrest.rpc(
            "sellers_near",
            NearbySellerParams(userLat = userLat, userLng = userLng, radiusKm = radiusKm)
        ).decodeList<SellerDistanceRow>()
        if (ranked.isEmpty()) return emptyList()

        val orderedIds = ranked.map { it.sellerId }.filter { it != currentUserId }.take(limit)
        val sellersById = supabase.from("seller_profiles").select(
            Columns.raw("id, shop_name, is_verified, logo_url, regions(name)")
        ) {
            filter { isIn("id", orderedIds) }
        }.decodeList<RecommendedSellerRow>().associateBy { it.id }

        return orderedIds.mapNotNull { sellersById[it]?.toRecommendedSeller() }
    }

    suspend fun getMyItems(sellerId: String): List<UsedItem> {
        val items = supabase.from("items").select(
            Columns.raw("id, title, price, stock, condition, status, item_photos(photo_url, is_cover), regions(name)")
        ) {
            filter {
                eq("seller_id", sellerId)
                neq("status", "deleted")
            }
            order("created_at", Order.DESCENDING)
        }.decodeList<ItemListingRow>().map { it.toUsedItem() }

        val viewCounts = getViewCountsForSeller()
        val favoriteCounts = getFavoriteCountsForSeller()
        val shareCounts = getShareCountsForSeller()
        return items.map {
            it.copy(
                viewCount = viewCounts[it.id] ?: 0,
                favoriteCount = favoriteCounts[it.id] ?: 0,
                shareCount = shareCounts[it.id] ?: 0,
            )
        }
    }

    suspend fun getRecentSoldItems(rangeStart: String?, rangeEnd: String?, limit: Int = 2): List<UsedItem> {
        val sellerId = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        return supabase.from("items").select(
            Columns.raw("id, title, price, stock, condition, status, item_photos(photo_url, is_cover), regions(name)")
        ) {
            filter {
                eq("seller_id", sellerId)
                eq("status", "sold")
                if (rangeStart != null) gte("sold_at", rangeStart)
                if (rangeEnd != null) lt("sold_at", rangeEnd)
            }
            order("sold_at", Order.DESCENDING)
            limit(limit.toLong())
        }.decodeList<ItemListingRow>().map { it.toUsedItem() }
    }

    suspend fun getViewCountsForSeller(): Map<String, Int> {
        return supabase.postgrest.rpc("item_view_counts_for_seller")
            .decodeList<ItemViewCountRow>()
            .associate { it.itemId to it.viewCount.toInt() }
    }

    suspend fun getFavoriteCountsForSeller(): Map<String, Int> {
        return supabase.postgrest.rpc("item_favorite_counts_for_seller")
            .decodeList<ItemFavoriteCountRow>()
            .associate { it.itemId to it.favoriteCount.toInt() }
    }

    suspend fun getShareCountsForSeller(): Map<String, Int> {
        return supabase.postgrest.rpc("item_share_counts_for_seller")
            .decodeList<ItemShareCountRow>()
            .associate { it.itemId to it.shareCount.toInt() }
    }

    suspend fun deleteItem(itemId: String) {
        supabase.from("items").update(ItemStatusUpdate(status = "deleted")) {
            filter { eq("id", itemId) }
        }
    }

    suspend fun markItemAsSold(itemId: String) {
        supabase.from("items").update(ItemStatusUpdate(status = "sold")) {
            filter { eq("id", itemId) }
        }
    }

    suspend fun countMyItems(sellerId: String): Int {
        val result = supabase.from("items").select {
            filter {
                eq("seller_id", sellerId)
                neq("status", "deleted")
            }
            count(Count.EXACT)
            head = true
        }
        return result.countOrNull()?.toInt() ?: 0
    }
}