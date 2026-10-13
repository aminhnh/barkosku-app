package com.barkosku.app.model

import com.barkosku.app.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class DiscussionInsert(
    @SerialName("item_id") val itemId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("parent_id") val parentId: String? = null,
    val content: String,
)

@Serializable
private data class DiscussionAuthorRow(
    @SerialName("full_name") val fullName: String,
    @SerialName("photo_url") val photoUrl: String? = null,
)

@Serializable
private data class DiscussionRow(
    val id: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("parent_id") val parentId: String? = null,
    val content: String,
    @SerialName("created_at") val createdAt: String? = null,
    val profiles: DiscussionAuthorRow? = null,
) {
    fun toDiscussionMessage() = DiscussionMessage(
        id = id,
        itemId = itemId,
        userId = userId,
        parentId = parentId,
        content = content,
        createdAt = createdAt,
        authorName = profiles?.fullName ?: "Pengguna",
        authorPhotoUrl = profiles?.photoUrl,
    )
}

data class DiscussionMessage(
    val id: String,
    val itemId: String,
    val userId: String,
    val parentId: String?,
    val content: String,
    val createdAt: String?,
    val authorName: String,
    val authorPhotoUrl: String?,
)

data class DiscussionThread(
    val question: DiscussionMessage,
    val replies: List<DiscussionMessage>,
)

object DiscussionRepository {

    private val columns = Columns.raw(
        "id, item_id, user_id, parent_id, content, created_at, profiles(full_name, photo_url)"
    )

    suspend fun getDiscussionThreads(itemId: String): List<DiscussionThread> {
        val rows = supabase.from("item_discussions").select(columns) {
            filter { eq("item_id", itemId) }
            order("created_at", Order.ASCENDING)
        }.decodeList<DiscussionRow>().map { it.toDiscussionMessage() }

        val repliesByParent = rows.filter { it.parentId != null }.groupBy { it.parentId }
        return rows.filter { it.parentId == null }
            .sortedByDescending { it.createdAt ?: "" }
            .map { question ->
                DiscussionThread(
                    question = question,
                    replies = repliesByParent[question.id] ?: emptyList(),
                )
            }
    }

    suspend fun postQuestion(itemId: String, content: String): DiscussionMessage {
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi tidak ditemukan. Silakan masuk kembali.")
        val row = supabase.from("item_discussions").insert(
            DiscussionInsert(itemId = itemId, userId = userId, content = content.trim())
        ) { select(columns) }.decodeSingle<DiscussionRow>()
        return row.toDiscussionMessage()
    }

    suspend fun postReply(itemId: String, parentId: String, content: String): DiscussionMessage {
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi tidak ditemukan. Silakan masuk kembali.")
        val row = supabase.from("item_discussions").insert(
            DiscussionInsert(itemId = itemId, userId = userId, parentId = parentId, content = content.trim())
        ) { select(columns) }.decodeSingle<DiscussionRow>()
        return row.toDiscussionMessage()
    }
}
