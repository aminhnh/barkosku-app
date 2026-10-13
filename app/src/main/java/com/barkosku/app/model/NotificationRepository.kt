package com.barkosku.app.model

import com.barkosku.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
enum class NotificationType {
    @SerialName("chat_message") CHAT_MESSAGE,
    @SerialName("offer_received") OFFER_RECEIVED,
    @SerialName("offer_accepted") OFFER_ACCEPTED,
    @SerialName("offer_denied") OFFER_DENIED,
    @SerialName("offer_updated") OFFER_UPDATED,
    @SerialName("offer_cancelled") OFFER_CANCELLED,
    @SerialName("discussion_started") DISCUSSION_STARTED,
    @SerialName("discussion_replied") DISCUSSION_REPLIED,
}

@Serializable
private data class NotificationRow(
    val id: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    @SerialName("item_id") val itemId: String? = null,
    @SerialName("conversation_id") val conversationId: String? = null,
    @SerialName("offer_id") val offerId: String? = null,
    @SerialName("discussion_id") val discussionId: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toNotification() = Notification(
        id = id,
        type = type,
        title = title,
        body = body,
        itemId = itemId,
        conversationId = conversationId,
        offerId = offerId,
        discussionId = discussionId,
        isRead = isRead,
        createdAt = createdAt,
    )
}

data class Notification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val itemId: String?,
    val conversationId: String?,
    val offerId: String?,
    val discussionId: String?,
    val isRead: Boolean,
    val createdAt: String?,
)

@Serializable
private data class MarkReadUpdate(@SerialName("is_read") val isRead: Boolean = true)

private val realtimeRecordJson = Json { ignoreUnknownKeys = true }

object NotificationRepository {

    fun decodeRealtimeInsert(record: JsonObject): Notification =
        realtimeRecordJson.decodeFromJsonElement<NotificationRow>(record).toNotification()

    suspend fun getNotifications(): List<Notification> {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return emptyList()
        return supabase.from("notifications").select {
            filter { eq("user_id", userId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<NotificationRow>().map { it.toNotification() }
    }

    suspend fun getUnreadCount(): Int {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return 0
        val result = supabase.from("notifications").select {
            filter {
                eq("user_id", userId)
                eq("is_read", false)
            }
            count(Count.EXACT)
            head = true
        }
        return result.countOrNull()?.toInt() ?: 0
    }

    suspend fun markAsRead(notificationId: String) {
        supabase.from("notifications").update(MarkReadUpdate()) {
            filter { eq("id", notificationId) }
        }
    }

    suspend fun markAllAsRead() {
        val userId = supabase.auth.currentUserOrNull()?.id ?: return
        supabase.from("notifications").update(MarkReadUpdate()) {
            filter {
                eq("user_id", userId)
                eq("is_read", false)
            }
        }
    }
}
