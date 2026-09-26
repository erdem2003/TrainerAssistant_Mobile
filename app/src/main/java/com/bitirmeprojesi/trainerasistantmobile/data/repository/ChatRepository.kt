package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ChatApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ConversationCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ConversationDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveActionRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveInviteRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveProgressRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MarkReadRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MessageCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MessageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import javax.inject.Inject
import javax.inject.Singleton

data class Conversation(
    val id: String,
    val peerUserId: String,
    val peerUsername: String,
    val peerDisplayName: String,
    val peerAvatarSeed: String,
    val unreadCount: Int,
    val lastMessage: String?,
    val lastMessageFromMe: Boolean,
    val lastMessageRedacted: Boolean,
    val lastMessageAtEpochMs: Long?,
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val seq: Int,
    val senderId: String,
    val body: String?,
    val redacted: Boolean,
    val createdAtEpochMs: Long,
)

data class MessagePage(val items: List<ChatMessage>, val nextBeforeSeq: Int?)

/**
 * `chat-service` işlemlerinin tek giriş noktası (ADR 0014, Faz S6).
 *
 * Gerçek zamanlı teslimat `RealtimeClient`'ın `frames` akışından ayrı geliyor
 * — bu repository yalnızca HTTP tarafını (geçmiş, gönderme, okundu işaretleme)
 * kapsar. `ChatViewModel` ikisini birleştirir.
 */
@Singleton
class ChatRepository @Inject constructor(
    private val api: ChatApi,
    private val gson: Gson,
) {
    suspend fun createConversation(peerUserId: String): ApiResult<Conversation> =
        when (val result = safeApiCall(gson) { api.createConversation(ConversationCreateRequest(peerUserId)) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun conversations(): ApiResult<List<Conversation>> =
        when (val result = safeApiCall(gson) { api.conversations() }) {
            is ApiResult.Success -> ApiResult.Success(result.data.items.map { it.toDomain() })
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun messages(conversationId: String, beforeSeq: Int? = null): ApiResult<MessagePage> =
        when (val result = safeApiCall(gson) { api.messages(conversationId, beforeSeq) }) {
            is ApiResult.Success -> ApiResult.Success(
                MessagePage(result.data.items.map { it.toDomain() }, result.data.nextBeforeSeq),
            )
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun sendMessage(conversationId: String, messageId: String, body: String): ApiResult<ChatMessage> =
        when (
            val result = safeApiCall(gson) { api.sendMessage(conversationId, MessageCreateRequest(messageId, body)) }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun markRead(conversationId: String, upToSeq: Int): ApiResult<Unit> =
        safeApiCall(gson) { api.markRead(conversationId, MarkReadRequest(upToSeq)) }

    // --- Canlı ortak antrenman (Faz S7) ----------------------------------------

    suspend fun inviteLiveSession(peerUserId: String, exerciseId: String): ApiResult<String> =
        when (val result = safeApiCall(gson) { api.inviteLiveSession(LiveInviteRequest(peerUserId, exerciseId)) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.sessionId)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun joinLiveSession(sessionId: String, peerUserId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.joinLiveSession(sessionId, LiveActionRequest(peerUserId)) }

    suspend fun sendLiveProgress(sessionId: String, peerUserId: String, reps: Int): ApiResult<Unit> =
        safeApiCall(gson) { api.sendLiveProgress(sessionId, LiveProgressRequest(peerUserId, reps)) }

    suspend fun endLiveSession(sessionId: String, peerUserId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.endLiveSession(sessionId, LiveActionRequest(peerUserId)) }
}

private fun ConversationDto.toDomain() = Conversation(
    id = id,
    peerUserId = peer.userId,
    peerUsername = peer.username,
    peerDisplayName = peer.displayName,
    peerAvatarSeed = peer.avatarSeed,
    unreadCount = unreadCount,
    lastMessage = lastMessage,
    lastMessageFromMe = lastMessageFromMe,
    lastMessageRedacted = lastMessageRedacted,
    lastMessageAtEpochMs = lastMessageAt,
)

private fun MessageDto.toDomain() = ChatMessage(
    id = id,
    conversationId = conversationId,
    seq = seq,
    senderId = senderId,
    body = body,
    redacted = redacted,
    createdAtEpochMs = createdAt,
)
