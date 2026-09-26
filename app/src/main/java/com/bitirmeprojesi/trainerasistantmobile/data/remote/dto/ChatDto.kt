package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/** `chat-service` sozlesmesi (ADR 0014, Faz S6). */

data class ConversationCreateRequest(
    @SerializedName("peer_user_id") val peerUserId: String,
)

data class ChatPeerDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
)

data class ConversationDto(
    @SerializedName("id") val id: String,
    @SerializedName("peer") val peer: ChatPeerDto,
    @SerializedName("unread_count") val unreadCount: Int,
    @SerializedName("last_message") val lastMessage: String?,
    @SerializedName("last_message_from_me") val lastMessageFromMe: Boolean,
    @SerializedName("last_message_redacted") val lastMessageRedacted: Boolean,
    @SerializedName("last_message_at") val lastMessageAt: Long?,
)

data class ConversationListResponseDto(
    @SerializedName("items") val items: List<ConversationDto>,
)

data class MessageCreateRequest(
    @SerializedName("id") val id: String,
    @SerializedName("body") val body: String,
)

data class MessageDto(
    @SerializedName("id") val id: String,
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("seq") val seq: Int,
    @SerializedName("sender_id") val senderId: String,
    @SerializedName("body") val body: String?,
    @SerializedName("redacted") val redacted: Boolean,
    @SerializedName("created_at") val createdAt: Long,
)

data class MessagePageDto(
    @SerializedName("items") val items: List<MessageDto>,
    @SerializedName("next_before_seq") val nextBeforeSeq: Int?,
)

data class MarkReadRequest(
    @SerializedName("up_to_seq") val upToSeq: Int,
)

// --- Canlı ortak antrenman (Faz S7) -------------------------------------------

data class LiveInviteRequest(
    @SerializedName("peer_user_id") val peerUserId: String,
    @SerializedName("exercise_id") val exerciseId: String,
)

data class LiveInviteResponseDto(
    @SerializedName("session_id") val sessionId: String,
)

data class LiveActionRequest(
    @SerializedName("peer_user_id") val peerUserId: String,
)

data class LiveProgressRequest(
    @SerializedName("peer_user_id") val peerUserId: String,
    @SerializedName("reps") val reps: Int,
)
