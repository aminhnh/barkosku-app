package com.barkosku.app.model

import com.barkosku.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
private data class ReviewItemPhotoRow(
    @SerialName("photo_url") val photoUrl: String,
    @SerialName("is_cover") val isCover: Boolean = false,
)

@Serializable
private data class ReviewItemRow(
    val title: String,
    @SerialName("item_photos") val photos: List<ReviewItemPhotoRow> = emptyList(),
) {
    fun coverPhotoUrl(): String? = (photos.firstOrNull { it.isCover } ?: photos.firstOrNull())?.photoUrl
}

@Serializable
private data class ReviewInsert(
    @SerialName("offer_id") val offerId: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("buyer_id") val buyerId: String,
    @SerialName("seller_id") val sellerId: String,
    val rating: Int,
    val comment: String? = null,
)

@Serializable
private data class ReviewResponseUpdate(
    @SerialName("seller_response") val sellerResponse: String,
    @SerialName("responded_at") val respondedAt: String,
)

@Serializable
private data class ReviewRow(
    val id: String,
    @SerialName("offer_id") val offerId: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("buyer_id") val buyerId: String,
    @SerialName("seller_id") val sellerId: String,
    val rating: Int,
    val comment: String? = null,
    @SerialName("seller_response") val sellerResponse: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("responded_at") val respondedAt: String? = null,
    val items: ReviewItemRow? = null,
) {
    fun toReview() = Review(
        id = id,
        offerId = offerId,
        itemId = itemId,
        buyerId = buyerId,
        sellerId = sellerId,
        rating = rating,
        comment = comment,
        sellerResponse = sellerResponse,
        createdAt = createdAt,
        respondedAt = respondedAt,
        itemTitle = items?.title ?: "",
        itemPhotoUrl = items?.coverPhotoUrl(),
    )
}

object ReviewRepository {

    private val reviewColumns = Columns.raw(
        "id, offer_id, item_id, buyer_id, seller_id, rating, comment, seller_response, created_at, responded_at, " +
            "items(title, item_photos(photo_url, is_cover))"
    )

    suspend fun getReviewForOffer(offerId: String): Review? {
        return supabase.from("reviews").select(reviewColumns) {
            filter { eq("offer_id", offerId) }
        }.decodeSingleOrNull<ReviewRow>()?.toReview()
    }

    suspend fun createReview(offerId: String, itemId: String, sellerId: String, rating: Int, comment: String?): Review {
        val buyerId = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi tidak ditemukan. Silakan masuk kembali.")
        val row = supabase.from("reviews").insert(
            ReviewInsert(
                offerId = offerId,
                itemId = itemId,
                buyerId = buyerId,
                sellerId = sellerId,
                rating = rating.coerceIn(1, 5),
                comment = comment?.ifBlank { null },
            )
        ) { select(reviewColumns) }.decodeSingle<ReviewRow>()
        return row.toReview()
    }

    suspend fun getReviewsForSeller(sellerId: String): List<Review> {
        return supabase.from("reviews").select(reviewColumns) {
            filter { eq("seller_id", sellerId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<ReviewRow>().map { it.toReview() }
    }

    suspend fun respondToReview(reviewId: String, response: String) {
        supabase.from("reviews").update(
            ReviewResponseUpdate(sellerResponse = response, respondedAt = Instant.now().toString())
        ) {
            filter { eq("id", reviewId) }
        }
    }
}

fun Exception.toReviewErrorMessage(): String = when {
    this is PostgrestRestException && code == "23505" ->
        "Kamu sudah memberikan ulasan untuk transaksi ini."

    else -> "Gagal mengirim ulasan."
}
