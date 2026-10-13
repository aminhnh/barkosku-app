package com.barkosku.app.model

import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDisplayCase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
private data class ConversationInsert(
    @SerialName("item_id") val itemId: String? = null,
    @SerialName("buyer_id") val buyerId: String,
    @SerialName("seller_id") val sellerId: String,
)

@Serializable
private data class ConversationItemInsert(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("item_id") val itemId: String,
)

@Serializable
private data class OfferInsert(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("buyer_id") val buyerId: String,
    @SerialName("seller_id") val sellerId: String,
    val amount: Long,
)

@Serializable
private data class AcceptOfferParams(@SerialName("offer_id") val offerId: String)

@Serializable
private data class CancelOfferParams(@SerialName("offer_id") val offerId: String)

@Serializable
private data class UpdateOfferParams(
    @SerialName("offer_id") val offerId: String,
    @SerialName("new_amount") val newAmount: Long,
)

@Serializable
private data class MessageInsert(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val content: String,
)

@Serializable
private data class MessageRow(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val content: String,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toMessage() = Message(
        id = id,
        conversationId = conversationId,
        senderId = senderId,
        content = content,
        createdAt = createdAt,
    )
}

@Serializable
private data class DenyOfferUpdate(val status: String)

@Serializable
private data class OfferRow(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("buyer_id") val buyerId: String,
    @SerialName("seller_id") val sellerId: String,
    val amount: Long,
    val status: OfferStatus,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    val items: ConversationItemRow? = null,
) {
    fun toOffer(seller: ConversationSellerRow? = null) = Offer(
        id = id,
        conversationId = conversationId,
        itemId = itemId,
        buyerId = buyerId,
        sellerId = sellerId,
        amount = amount,
        status = status,
        createdAt = createdAt,
        resolvedAt = resolvedAt,
        itemTitle = items?.title ?: "",
        itemPhotoUrl = items?.coverPhotoUrl(),
        itemLocation = resolveItemLocation(seller),
    )

    private fun resolveItemLocation(seller: ConversationSellerRow?): String? {
        val cityName = items?.regions?.name?.toDisplayCase()
        if (status != OfferStatus.ACCEPTED) return cityName
        val usesSellerDefaultLocation = items?.kelurahanDesaId == null || items.kelurahanDesaId == seller?.kelurahanDesaId
        val sellerAddress = seller?.addressText
        return if (usesSellerDefaultLocation && !sellerAddress.isNullOrBlank()) sellerAddress else cityName
    }
}

@Serializable
private data class ItemReferenceRow(
    val id: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("created_at") val createdAt: String? = null,
    val items: ConversationItemRow? = null,
) {
    fun toItemReference() = ItemReference(
        id = id,
        itemId = itemId,
        itemTitle = items?.title ?: "",
        itemPrice = formatRupiah(items?.price ?: 0L),
        itemPhotoUrl = items?.coverPhotoUrl(),
        createdAt = createdAt,
    )
}

@Serializable
private data class ConversationItemPhotoRow(
    @SerialName("photo_url") val photoUrl: String,
    @SerialName("is_cover") val isCover: Boolean = false,
)

@Serializable
private data class ConversationItemRegionRow(val name: String)

@Serializable
private data class ConversationItemRow(
    val title: String,
    val price: Long,
    @SerialName("max_offer") val maxOffer: Long? = null,
    @SerialName("item_photos") val photos: List<ConversationItemPhotoRow> = emptyList(),
    val regions: ConversationItemRegionRow? = null,
    @SerialName("kelurahan_desa_id") val kelurahanDesaId: String? = null,
) {
    fun coverPhotoUrl(): String? = (photos.firstOrNull { it.isCover } ?: photos.firstOrNull())?.photoUrl
}

@Serializable
private data class ConversationBuyerRow(
    @SerialName("full_name") val fullName: String,
    @SerialName("photo_url") val photoUrl: String? = null,
)

@Serializable
private data class ConversationSellerRow(
    @SerialName("shop_name") val shopName: String,
    @SerialName("logo_url") val logoUrl: String? = null,
    @SerialName("address_text") val addressText: String? = null,
    @SerialName("kelurahan_desa_id") val kelurahanDesaId: String? = null,
)

@Serializable
private data class ConversationRow(
    val id: String,
    @SerialName("item_id") val itemId: String? = null,
    @SerialName("buyer_id") val buyerId: String,
    @SerialName("seller_id") val sellerId: String,
    @SerialName("created_at") val createdAt: String? = null,
    val items: ConversationItemRow? = null,
    val profiles: ConversationBuyerRow? = null,
    @SerialName("seller_profiles") val sellerProfiles: ConversationSellerRow? = null,
    val offers: List<OfferRow> = emptyList(),
    val messages: List<MessageRow> = emptyList(),
    @SerialName("conversation_items") val itemReferences: List<ItemReferenceRow> = emptyList(),
)

data class ItemReference(
    val id: String,
    val itemId: String,
    val itemTitle: String,
    val itemPrice: String,
    val itemPhotoUrl: String?,
    val createdAt: String?,
)

data class Conversation(
    val id: String,
    val itemId: String?,
    val buyerId: String,
    val sellerId: String,
    val itemTitle: String,
    val itemPrice: String,
    val itemPhotoUrl: String?,
    val counterpartName: String,
    val counterpartPhotoUrl: String?,
    val isSelling: Boolean,
    val latestOffer: Offer?,
    val latestMessage: Message?,
    val isUnread: Boolean = false,
)

data class ConversationThread(
    val id: String,
    val itemId: String?,
    val itemTitle: String,
    val itemPrice: String,
    val itemPriceRaw: Long,
    val itemMaxOffer: Long?,
    val itemPhotoUrl: String?,
    val sellerId: String,
    val counterpartName: String,
    val isSelling: Boolean,
    val offers: List<Offer>,
    val messages: List<Message>,
    val itemReferences: List<ItemReference>,
)

@Serializable
private data class ConversationReadRow(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("last_read_at") val lastReadAt: String? = null,
)

object ChatRepository {

    suspend fun getOrCreateConversation(itemId: String?, sellerId: String): Conversation? {
        val buyerId = supabase.auth.currentUserOrNull()?.id ?: return null
        if (buyerId == sellerId) return null

        val existing = supabase.from("conversations").select(conversationColumns) {
            filter {
                eq("buyer_id", buyerId)
                eq("seller_id", sellerId)
            }
        }.decodeSingleOrNull<ConversationRow>()

        if (existing == null) {
            val created = supabase.from("conversations").insert(
                ConversationInsert(itemId = itemId, buyerId = buyerId, sellerId = sellerId)
            ) { select() }.decodeSingle<ConversationRow>()
            if (itemId != null) {
                supabase.from("conversation_items").insert(
                    ConversationItemInsert(conversationId = created.id, itemId = itemId)
                )
            }
        } else if (itemId != null && existing.itemId != itemId) {
            supabase.from("conversation_items").insert(
                ConversationItemInsert(conversationId = existing.id, itemId = itemId)
            )
        } else {
            return existing.toConversation(buyerId)
        }

        val refreshed = supabase.from("conversations").select(conversationColumns) {
            filter {
                eq("buyer_id", buyerId)
                eq("seller_id", sellerId)
            }
        }.decodeSingle<ConversationRow>()
        return refreshed.toConversation(buyerId)
    }

    suspend fun createOffer(conversationId: String, itemId: String, sellerId: String, amount: Long): Offer {
        val buyerId = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi tidak ditemukan. Silakan masuk kembali.")
        if (buyerId == sellerId) throw IllegalStateException("Tidak dapat menawar iklan milik sendiri.")
        val row = supabase.from("offers").insert(
            OfferInsert(
                conversationId = conversationId,
                itemId = itemId,
                buyerId = buyerId,
                sellerId = sellerId,
                amount = amount,
            )
        ) { select() }.decodeSingle<OfferRow>()
        return row.toOffer()
    }

    suspend fun acceptOffer(offerId: String) {
        supabase.postgrest.rpc("accept_offer", AcceptOfferParams(offerId))
    }

    suspend fun denyOffer(offerId: String) {
        supabase.from("offers").update(DenyOfferUpdate(status = "denied")) {
            filter {
                eq("id", offerId)
                eq("status", "pending")
            }
        }
    }

    suspend fun cancelOffer(offerId: String) {
        supabase.postgrest.rpc("cancel_offer", CancelOfferParams(offerId))
    }

    suspend fun updateOffer(offerId: String, newAmount: Long) {
        supabase.postgrest.rpc("update_offer", UpdateOfferParams(offerId, newAmount))
    }

    suspend fun getConversationThread(conversationId: String): ConversationThread? {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return null
        val row = supabase.from("conversations").select(threadColumns) {
            filter { eq("id", conversationId) }
        }.decodeSingleOrNull<ConversationRow>() ?: return null

        val isSelling = row.sellerId == userId
        return ConversationThread(
            id = row.id,
            itemId = row.itemId,
            itemTitle = row.items?.title ?: "",
            itemPrice = formatRupiah(row.items?.price ?: 0L),
            itemPriceRaw = row.items?.price ?: 0L,
            itemMaxOffer = row.items?.maxOffer,
            itemPhotoUrl = row.items?.coverPhotoUrl(),
            sellerId = row.sellerId,
            counterpartName = row.counterpartName(isSelling),
            isSelling = isSelling,
            offers = row.offers.sortedBy { it.createdAt }.map { it.toOffer(row.sellerProfiles) },
            messages = row.messages.sortedBy { it.createdAt }.map { it.toMessage() },
            itemReferences = row.itemReferences.sortedBy { it.createdAt }.map { it.toItemReference() },
        )
    }

    suspend fun sendMessage(conversationId: String, content: String): Message {
        val senderId = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi tidak ditemukan. Silakan masuk kembali.")
        val row = supabase.from("messages").insert(
            MessageInsert(conversationId = conversationId, senderId = senderId, content = content.trim())
        ) { select() }.decodeSingle<MessageRow>()
        return row.toMessage()
    }

    suspend fun getConversations(): List<Conversation> {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        val rows = supabase.from("conversations").select(conversationColumns) {
            filter {
                or {
                    eq("buyer_id", userId)
                    eq("seller_id", userId)
                }
            }
            order("created_at", Order.DESCENDING)
        }.decodeList<ConversationRow>()

        val lastReadByConversation = supabase.from("conversation_reads")
            .select(Columns.raw("conversation_id, last_read_at")) {
                filter { eq("user_id", userId) }
            }.decodeList<ConversationReadRow>()
            .associate { it.conversationId to it.lastReadAt }

        return rows.map { it.toConversation(userId, lastReadByConversation[it.id]) }
    }

    suspend fun markConversationRead(conversationId: String) {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        supabase.from("conversation_reads").upsert(
            ConversationReadRow(
                conversationId = conversationId,
                userId = userId,
                lastReadAt = Instant.now().toString(),
            )
        )
    }

    private const val offerColumns =
        "offers(id, conversation_id, item_id, buyer_id, seller_id, amount, status, created_at, resolved_at, " +
            "items(title, price, item_photos(photo_url, is_cover), regions(name), kelurahan_desa_id))"

    private val conversationColumns = Columns.raw(
        "id, item_id, buyer_id, seller_id, created_at, " +
            "items(title, price, item_photos(photo_url, is_cover)), " +
            "profiles!conversations_buyer_id_fkey(full_name, photo_url), seller_profiles(shop_name, logo_url), " +
            "$offerColumns, " +
            "messages(id, conversation_id, sender_id, content, created_at)"
    )

    private val threadColumns = Columns.raw(
        "id, item_id, buyer_id, seller_id, created_at, " +
            "items(title, price, max_offer, item_photos(photo_url, is_cover)), " +
            "profiles!conversations_buyer_id_fkey(full_name, photo_url), seller_profiles(shop_name, logo_url, address_text, kelurahan_desa_id), " +
            "$offerColumns, " +
            "messages(id, conversation_id, sender_id, content, created_at), " +
            "conversation_items(id, item_id, created_at, items(title, price, item_photos(photo_url, is_cover)))"
    )

    private fun ConversationRow.counterpartName(isSelling: Boolean): String =
        if (isSelling) profiles?.fullName ?: "Pembeli" else sellerProfiles?.shopName ?: "Penjual"

    private fun ConversationRow.counterpartPhotoUrl(isSelling: Boolean): String? =
        if (isSelling) profiles?.photoUrl else sellerProfiles?.logoUrl

    private fun ConversationRow.toConversation(currentUserId: String, lastReadAt: String? = null): Conversation {
        val isSelling = sellerId == currentUserId
        val latestMessage = messages.maxByOrNull { it.createdAt ?: "" }?.toMessage()
        return Conversation(
            id = id,
            itemId = itemId,
            buyerId = buyerId,
            sellerId = sellerId,
            itemTitle = items?.title ?: "",
            itemPrice = formatRupiah(items?.price ?: 0L),
            itemPhotoUrl = items?.coverPhotoUrl(),
            counterpartName = counterpartName(isSelling),
            counterpartPhotoUrl = counterpartPhotoUrl(isSelling),
            isSelling = isSelling,
            latestOffer = offers.maxByOrNull { it.createdAt ?: "" }?.toOffer(),
            latestMessage = latestMessage,
            isUnread = latestMessage != null &&
                latestMessage.senderId != currentUserId &&
                (lastReadAt == null || (latestMessage.createdAt ?: "") > lastReadAt),
        )
    }
}

private val OFFER_AMOUNT_ERRORS = listOf(
    "Harga pas, penawaran harus sama dengan harga produk.",
    "Penawaran di bawah harga minimal.",
    "Penawaran melebihi harga produk.",
)

fun Exception.toOfferErrorMessage(): String {
    val amountError = (this as? PostgrestRestException)?.message
        ?.let { message -> OFFER_AMOUNT_ERRORS.firstOrNull { it in message } }
    return when {
        amountError != null -> amountError

        this is PostgrestRestException && code == "23505" ->
            "Kamu masih punya tawaran yang menunggu jawaban penjual."

        this is PostgrestRestException && (message?.contains("no longer pending") == true) ->
            "Tawaran ini sudah tidak berlaku."

        this is PostgrestRestException && (message?.contains("no longer available") == true) ->
            "Barang ini sudah tidak tersedia."

        else -> "Terjadi kesalahan. Silakan coba lagi."
    }
}
