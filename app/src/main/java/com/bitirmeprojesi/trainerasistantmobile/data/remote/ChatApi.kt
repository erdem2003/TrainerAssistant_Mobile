package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ConversationCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ConversationDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ConversationListResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveActionRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveInviteRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveInviteResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LiveProgressRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MarkReadRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MessageCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MessageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MessagePageDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** `chat-service` uçları (ADR 0014, Faz S6). Yazma her zaman buradan —
 * soket (`RealtimeClient`) yalnızca alıcı. */
interface ChatApi {

    @POST("v1/chat/conversations")
    suspend fun createConversation(@Body body: ConversationCreateRequest): Response<ConversationDto>

    @GET("v1/chat/conversations")
    suspend fun conversations(): Response<ConversationListResponseDto>

    @GET("v1/chat/conversations/{conversationId}/messages")
    suspend fun messages(
        @Path("conversationId") conversationId: String,
        @Query("before_seq") beforeSeq: Int? = null,
        @Query("limit") limit: Int? = null,
    ): Response<MessagePageDto>

    @POST("v1/chat/conversations/{conversationId}/messages")
    suspend fun sendMessage(
        @Path("conversationId") conversationId: String,
        @Body body: MessageCreateRequest,
    ): Response<MessageDto>

    @POST("v1/chat/conversations/{conversationId}/read")
    suspend fun markRead(
        @Path("conversationId") conversationId: String,
        @Body body: MarkReadRequest,
    ): Response<Unit>

    // --- Canlı ortak antrenman (Faz S7) — saf röle, kalıcı veri yok ---

    @POST("v1/chat/live/invite")
    suspend fun inviteLiveSession(@Body body: LiveInviteRequest): Response<LiveInviteResponseDto>

    @POST("v1/chat/live/{sessionId}/join")
    suspend fun joinLiveSession(@Path("sessionId") sessionId: String, @Body body: LiveActionRequest): Response<Unit>

    @POST("v1/chat/live/{sessionId}/progress")
    suspend fun sendLiveProgress(@Path("sessionId") sessionId: String, @Body body: LiveProgressRequest): Response<Unit>

    @POST("v1/chat/live/{sessionId}/end")
    suspend fun endLiveSession(@Path("sessionId") sessionId: String, @Body body: LiveActionRequest): Response<Unit>
}
