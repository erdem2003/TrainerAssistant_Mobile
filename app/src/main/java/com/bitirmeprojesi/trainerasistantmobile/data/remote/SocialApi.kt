package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CommentCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CommentDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CommentPageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.FeedPageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeListResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ClipResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ClipUploadRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.FriendListResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.FriendRequestBody
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.FriendshipStatusDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.KudosResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LeaderboardResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.NotificationPageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PendingRequestsResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PostCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PostDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PostPendingDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileSearchResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SocialProfileDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.UsernameClaimRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/**
 * `social-service` ucları (ADR 0014). Aynı gateway'den geçiyor, aynı Retrofit
 * örneği paylaşılıyor — `PlanApi`/`HealthApi` ile aynı gerekçe.
 */
interface SocialApi {

    @POST("v1/social/profiles/username")
    suspend fun claimUsername(@Body body: UsernameClaimRequest): Response<SocialProfileDto>

    @GET("v1/social/profiles/me")
    suspend fun myProfile(): Response<SocialProfileDto>

    @GET("v1/social/profiles/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int? = null,
    ): Response<ProfileSearchResponseDto>

    @GET("v1/social/profiles/{userId}")
    suspend fun profile(@Path("userId") userId: String): Response<ProfileSummaryDto>

    @GET("v1/social/friendships")
    suspend fun friends(): Response<FriendListResponseDto>

    @GET("v1/social/friendships/requests")
    suspend fun pendingRequests(): Response<PendingRequestsResponseDto>

    @POST("v1/social/friendships")
    suspend fun sendFriendRequest(@Body body: FriendRequestBody): Response<FriendshipStatusDto>

    @POST("v1/social/friendships/{requesterId}/accept")
    suspend fun acceptFriendRequest(@Path("requesterId") requesterId: String): Response<Unit>

    @POST("v1/social/friendships/{requesterId}/reject")
    suspend fun rejectFriendRequest(@Path("requesterId") requesterId: String): Response<Unit>

    @DELETE("v1/social/friendships/{friendId}")
    suspend fun removeFriend(@Path("friendId") friendId: String): Response<Unit>

    @POST("v1/social/posts")
    suspend fun createPost(@Body body: PostCreateRequest): Response<PostPendingDto>

    @DELETE("v1/social/posts/{postId}")
    suspend fun deletePost(@Path("postId") postId: String): Response<Unit>

    @GET("v1/social/feed")
    suspend fun feed(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): Response<FeedPageDto>

    @POST("v1/social/posts/{postId}/likes")
    suspend fun likePost(@Path("postId") postId: String): Response<Unit>

    @DELETE("v1/social/posts/{postId}/likes")
    suspend fun unlikePost(@Path("postId") postId: String): Response<Unit>

    @POST("v1/social/posts/{postId}/comments")
    suspend fun addComment(@Path("postId") postId: String, @Body body: CommentCreateRequest): Response<CommentDto>

    @GET("v1/social/posts/{postId}/comments")
    suspend fun comments(
        @Path("postId") postId: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): Response<CommentPageDto>

    /** Faz S13 — bir üst yorumun tüm yanıtları, sayfalamasız. */
    @GET("v1/social/posts/{postId}/comments/{commentId}/replies")
    suspend fun fetchReplies(
        @Path("postId") postId: String,
        @Path("commentId") commentId: String,
    ): Response<List<CommentDto>>

    /** Herkese açık haftalık lig — ilk çağrı izleyiciyi bu haftanın grubuna yerleştirir. */
    @GET("v1/social/league")
    suspend fun league(): Response<com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LeagueDto>

    @GET("v1/social/leaderboards/weekly")
    suspend fun weeklyLeaderboard(
        @Query("week_start") weekStart: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<LeaderboardResponseDto>

    @GET("v1/social/notifications")
    suspend fun notifications(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): Response<NotificationPageDto>

    @POST("v1/social/notifications/read")
    suspend fun markAllNotificationsRead(): Response<Unit>

    // --- Meydan okuma + kudos (Faz S9) ---

    @POST("v1/social/challenges")
    suspend fun createChallenge(@Body body: ChallengeCreateRequest): Response<ChallengeDto>

    @GET("v1/social/challenges")
    suspend fun challenges(): Response<ChallengeListResponseDto>

    @POST("v1/social/challenges/{challengeId}/join")
    suspend fun joinChallenge(@Path("challengeId") challengeId: String): Response<ChallengeDto>

    @POST("v1/social/workouts/{workoutId}/kudos")
    suspend fun giveKudos(@Path("workoutId") workoutId: String): Response<KudosResponseDto>

    @DELETE("v1/social/workouts/{workoutId}/kudos")
    suspend fun removeKudos(@Path("workoutId") workoutId: String): Response<KudosResponseDto>

    // --- İskelet klibi paylaşımı (ADR 0015, Faz S11) ---

    @POST("v1/social/posts/{postId}/clip")
    suspend fun uploadClip(@Path("postId") postId: String, @Body body: ClipUploadRequest): Response<ClipResponseDto>

    @GET("v1/social/posts/{postId}/clip")
    suspend fun fetchClip(@Path("postId") postId: String): Response<ClipResponseDto>

    // --- Motivasyon gönderisi (ADR 0016, Faz S12) --------------------------------
    //
    // Antrenmana bağlı DEĞİL — serbest metin + opsiyonel fotoğraf, Twitter/X
    // tarzı motivasyon paylaşımı. `photo` null'sa yalnızca metin gönderilir.

    @Multipart
    @POST("v1/social/posts/motivation")
    suspend fun createMotivationPost(
        @Part("id") id: RequestBody,
        @Part("note") note: RequestBody,
        @Part photo: MultipartBody.Part?,
    ): Response<PostDto>

    /**
     * `@Streaming`: gövde belleğe tam alınmadan okunuyor — fotoğraf birkaç MB
     * olabilir, `Streaming` olmasaydı Retrofit yanıtı önce tamamen belleğe
     * indirirdi.
     */
    @Streaming
    @GET("v1/social/posts/{postId}/photo")
    suspend fun fetchPostPhoto(@Path("postId") postId: String): Response<ResponseBody>
}
