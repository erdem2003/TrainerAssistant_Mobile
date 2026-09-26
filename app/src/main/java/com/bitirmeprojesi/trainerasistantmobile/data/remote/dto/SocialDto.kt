package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * social-service sozlesmesi (ADR 0014).
 *
 * `avatar_seed` KULLANICI SECMIYOR — sunucu `user_id`'den turetiyor. Istemci
 * bunu baş harflerle renkli bir daire cizmek icin (renk secimi) kullanir,
 * `ui/components/InitialsAvatar.kt`.
 */

// --- Profil ------------------------------------------------------------------

data class UsernameClaimRequest(
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
)

data class SocialProfileDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
    @SerializedName("social_enabled") val socialEnabled: Boolean,
)

data class ProfileSummaryDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
    // ADR 0017 — yalnızca arama sonuçlarında dolu: "NONE" | "PENDING_OUTGOING"
    // | "PENDING_INCOMING" | "FRIENDS". `GET /profiles/{id}` yanıtında null.
    @SerializedName("relationship_status") val relationshipStatus: String? = null,
)

data class ProfileSearchResponseDto(
    @SerializedName("items") val items: List<ProfileSummaryDto>,
)

// --- Arkadaşlık ----------------------------------------------------------------

data class FriendRequestBody(
    @SerializedName("user_id") val userId: String,
)

data class FriendshipStatusDto(
    @SerializedName("status") val status: String,
)

data class FriendDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
    /** Epoch milisaniye — arkadaşlığın kabul edildiği an. */
    @SerializedName("since") val since: Long,
)

data class FriendListResponseDto(
    @SerializedName("items") val items: List<FriendDto>,
)

data class PendingRequestDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
    @SerializedName("requested_at") val requestedAt: Long,
)

data class PendingRequestsResponseDto(
    @SerializedName("incoming") val incoming: List<PendingRequestDto>,
    @SerializedName("outgoing") val outgoing: List<PendingRequestDto>,
)

// --- Gönderi / feed (Faz S4) --------------------------------------------------

data class PostCreateRequest(
    @SerializedName("id") val id: String,
    @SerializedName("workout_id") val workoutId: String,
    @SerializedName("note") val note: String,
)

data class PostPendingDto(
    @SerializedName("id") val id: String,
    @SerializedName("status") val status: String,
)

data class PostAuthorDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
)

/**
 * ADR 0016 — `post_type` "WORKOUT" ya da "MOTIVATION". Motivasyon gönderisinde
 * antrenmana özel altı alan (workout_id..best_set_reps) hep null: gönderi
 * hiçbir antrenmana bağlı değil, `has_photo=true` ise
 * `GET /v1/social/posts/{id}/photo`'dan fotoğraf çekilir.
 */
data class PostDto(
    @SerializedName("id") val id: String,
    @SerializedName("author") val author: PostAuthorDto,
    @SerializedName("post_type") val postType: String = "WORKOUT",
    @SerializedName("workout_id") val workoutId: String?,
    @SerializedName("note") val note: String,
    @SerializedName("exercise_id") val exerciseId: String?,
    @SerializedName("total_sets") val totalSets: Int?,
    @SerializedName("total_reps") val totalReps: Int?,
    @SerializedName("reps_with_errors") val repsWithErrors: Int?,
    @SerializedName("best_set_reps") val bestSetReps: Int?,
    @SerializedName("has_photo") val hasPhoto: Boolean = false,
    @SerializedName("like_count") val likeCount: Int,
    @SerializedName("comment_count") val commentCount: Int,
    @SerializedName("liked_by_me") val likedByMe: Boolean,
    @SerializedName("has_clip") val hasClip: Boolean,
    @SerializedName("created_at") val createdAt: Long,
)

// --- İskelet klibi paylaşımı (ADR 0015, Faz S11) -------------------------------
//
// ★ YALNIZCA SAYI, HİÇ GÖRÜNTÜ YOK ★ `landmarks`, `:core`'un `PoseFrame.
// landmarks: Map<LandmarkType, Landmark>` eşleniğinin JSON hâli — anahtar
// `LandmarkType.name`, değer `[x, y, likelihood]` üçlüsü. Bkz. ADR 0015.

data class ClipFrameDto(
    @SerializedName("t") val timestampNanos: Long,
    @SerializedName("landmarks") val landmarks: Map<String, List<Float>>,
)

data class ClipUploadRequest(
    @SerializedName("frames") val frames: List<ClipFrameDto>,
    @SerializedName("form_errors") val formErrors: List<String>,
    // `PoseOverlay`'in `ViewTransform.fitCenter`'ı bunu kullanıyor — hiç
    // gönderilmezse oynatıcı skeleton'ı yanlış oranla çizer (ADR 0015).
    @SerializedName("image_width") val imageWidth: Int,
    @SerializedName("image_height") val imageHeight: Int,
)

data class ClipResponseDto(
    @SerializedName("post_id") val postId: String,
    @SerializedName("frames") val frames: List<ClipFrameDto>,
    @SerializedName("form_errors") val formErrors: List<String>,
    @SerializedName("frame_count") val frameCount: Int,
    @SerializedName("image_width") val imageWidth: Int,
    @SerializedName("image_height") val imageHeight: Int,
)

data class FeedPageDto(
    @SerializedName("items") val items: List<PostDto>,
    @SerializedName("next_cursor") val nextCursor: String?,
)

data class CommentCreateRequest(
    @SerializedName("id") val id: String,
    @SerializedName("body") val body: String,
    // Faz S13 — doluysa bu bir YANIT (yoruma yorum), boşsa gönderiye
    // doğrudan üst seviye yorum.
    @SerializedName("parent_comment_id") val parentCommentId: String? = null,
)

data class CommentDto(
    @SerializedName("id") val id: String,
    @SerializedName("post_id") val postId: String,
    @SerializedName("author") val author: PostAuthorDto,
    @SerializedName("body") val body: String,
    @SerializedName("parent_comment_id") val parentCommentId: String? = null,
    @SerializedName("reply_count") val replyCount: Int = 0,
    @SerializedName("created_at") val createdAt: Long,
)

data class CommentPageDto(
    @SerializedName("items") val items: List<CommentDto>,
    @SerializedName("next_cursor") val nextCursor: String?,
)

// --- Haftalık skor tablosu (Faz S5) -------------------------------------------

data class LeaderboardEntryDto(
    @SerializedName("rank") val rank: Int,
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
    @SerializedName("is_me") val isMe: Boolean,
    @SerializedName("score") val score: Int,
    @SerializedName("total_reps") val totalReps: Int,
    @SerializedName("clean_reps") val cleanReps: Int,
    @SerializedName("total_sets") val totalSets: Int,
    @SerializedName("active_days") val activeDays: Int,
)

data class LeaderboardResponseDto(
    @SerializedName("week_start") val weekStart: String,
    @SerializedName("items") val items: List<LeaderboardEntryDto>,
)

// --- Bildirimler (Faz S8) ------------------------------------------------------

data class NotificationActorDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String?,
    @SerializedName("display_name") val displayName: String?,
    @SerializedName("avatar_seed") val avatarSeed: String?,
)

data class NotificationDto(
    @SerializedName("id") val id: String,
    @SerializedName("type") val type: String,
    @SerializedName("actor") val actor: NotificationActorDto,
    @SerializedName("subject_id") val subjectId: String,
    @SerializedName("created_at") val createdAt: Long,
    @SerializedName("read") val read: Boolean,
)

data class NotificationPageDto(
    @SerializedName("items") val items: List<NotificationDto>,
    @SerializedName("unread_count") val unreadCount: Int,
    @SerializedName("next_cursor") val nextCursor: String?,
)

// --- Meydan okuma + kudos (Faz S9) ---------------------------------------------

data class ChallengeCreateRequest(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("exercise_id") val exerciseId: String?,
    @SerializedName("target_reps") val targetReps: Int,
    @SerializedName("starts_at") val startsAt: Long,
    @SerializedName("ends_at") val endsAt: Long,
)

data class ChallengeParticipantDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String?,
    @SerializedName("display_name") val displayName: String?,
    @SerializedName("avatar_seed") val avatarSeed: String?,
    @SerializedName("progress_reps") val progressReps: Int,
    @SerializedName("is_me") val isMe: Boolean,
)

data class ChallengeDto(
    @SerializedName("id") val id: String,
    @SerializedName("creator_id") val creatorId: String,
    @SerializedName("title") val title: String,
    @SerializedName("exercise_id") val exerciseId: String?,
    @SerializedName("target_reps") val targetReps: Int,
    @SerializedName("starts_at") val startsAt: Long,
    @SerializedName("ends_at") val endsAt: Long,
    @SerializedName("participants") val participants: List<ChallengeParticipantDto>,
)

data class ChallengeListResponseDto(
    @SerializedName("items") val items: List<ChallengeDto>,
)

data class KudosResponseDto(
    @SerializedName("workout_id") val workoutId: String,
    @SerializedName("kudos_count") val kudosCount: Int,
    @SerializedName("given_by_me") val givenByMe: Boolean,
)
