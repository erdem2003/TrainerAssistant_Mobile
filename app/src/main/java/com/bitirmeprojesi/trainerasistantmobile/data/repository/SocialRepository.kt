package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.SocialApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CommentCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CommentDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.FriendDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.FriendRequestBody
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeParticipantDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ClipFrameDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ClipUploadRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.KudosResponseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LeaderboardEntryDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.NotificationDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PendingRequestDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PostCreateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PostDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SocialProfileDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.UsernameClaimRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

/** Kendi ya da başkasının sosyal profili — arama/profil ucu için.
 * `relationshipStatus` yalnızca arama sonucunda dolu (ADR 0017) — "NONE" |
 * "PENDING_OUTGOING" | "PENDING_INCOMING" | "FRIENDS" | null. */
data class SocialProfileSummary(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarSeed: String,
    val relationshipStatus: String? = null,
)

/** `GET /v1/social/profiles/me` — kendi profilin, henüz açılmamışsa boş. */
data class MySocialProfile(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarSeed: String,
    val socialEnabled: Boolean,
)

data class Friend(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarSeed: String,
    val sinceEpochMs: Long,
)

data class PendingRequest(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarSeed: String,
    val requestedAtEpochMs: Long,
)

data class PendingRequests(
    val incoming: List<PendingRequest>,
    val outgoing: List<PendingRequest>,
)

/** ADR 0016 — `postType` "WORKOUT" ya da "MOTIVATION". Antrenmana özel altı
 * alan yalnızca WORKOUT'ta dolu; MOTIVATION'da `hasPhoto` yol gösterir. */
data class Post(
    val id: String,
    val authorUserId: String,
    val authorUsername: String,
    val authorDisplayName: String,
    val authorAvatarSeed: String,
    val postType: String,
    val workoutId: String?,
    val note: String,
    val exerciseId: String?,
    val totalSets: Int?,
    val totalReps: Int?,
    val repsWithErrors: Int?,
    val bestSetReps: Int?,
    val hasPhoto: Boolean,
    val likeCount: Int,
    val commentCount: Int,
    val likedByMe: Boolean,
    val hasClip: Boolean,
    val createdAtEpochMs: Long,
)

data class FeedPage(val items: List<Post>, val nextCursor: String?)

/** ADR: yoruma yorum (Faz S13) — `parentCommentId` doluysa bu bir YANIT,
 * `replyCount` yalnızca üst seviye yorumlarda anlamlı (bir yanıtta hep 0). */
data class Comment(
    val id: String,
    val postId: String,
    val authorUserId: String,
    val authorUsername: String,
    val authorDisplayName: String,
    val authorAvatarSeed: String,
    val body: String,
    val parentCommentId: String?,
    val replyCount: Int,
    val createdAtEpochMs: Long,
)

data class CommentPage(val items: List<Comment>, val nextCursor: String?)

data class ChallengeParticipant(
    val userId: String,
    val username: String?,
    val displayName: String?,
    val avatarSeed: String?,
    val progressReps: Int,
    val isMe: Boolean,
)

data class Challenge(
    val id: String,
    val creatorId: String,
    val title: String,
    val exerciseId: String?,
    val targetReps: Int,
    val startsAtEpochMs: Long,
    val endsAtEpochMs: Long,
    val participants: List<ChallengeParticipant>,
)

data class KudosState(val workoutId: String, val kudosCount: Int, val givenByMe: Boolean)

data class NotificationItem(
    val id: String,
    val type: String,
    val actorUserId: String,
    val actorUsername: String?,
    val actorDisplayName: String?,
    val actorAvatarSeed: String?,
    val subjectId: String,
    val createdAtEpochMs: Long,
    val read: Boolean,
)

data class NotificationPage(val items: List<NotificationItem>, val unreadCount: Int, val nextCursor: String?)

data class LeaderboardEntry(
    val rank: Int,
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarSeed: String,
    val isMe: Boolean,
    val score: Int,
    val totalReps: Int,
    val cleanReps: Int,
    val totalSets: Int,
    val activeDays: Int,
)

/**
 * `social-service` işlemlerinin tek giriş noktası (ADR 0014).
 *
 * DTO ↔ ALAN MODELİ DÖNÜŞÜMÜ BURADA — `PlanRepository`/`UserRepository` ile
 * aynı desen. ViewModel'ler `*Dto` görmüyor.
 */
@Singleton
class SocialRepository @Inject constructor(
    private val api: SocialApi,
    private val gson: Gson,
) {
    suspend fun claimUsername(username: String, displayName: String): ApiResult<MySocialProfile> =
        when (
            val result = safeApiCall(gson) {
                api.claimUsername(UsernameClaimRequest(username, displayName))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun myProfile(): ApiResult<MySocialProfile> =
        when (val result = safeApiCall(gson) { api.myProfile() }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun search(query: String): ApiResult<List<SocialProfileSummary>> =
        when (val result = safeApiCall(gson) { api.search(query) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.items.map { it.toDomain() })
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun profile(userId: String): ApiResult<SocialProfileSummary> =
        when (val result = safeApiCall(gson) { api.profile(userId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun friends(): ApiResult<List<Friend>> =
        when (val result = safeApiCall(gson) { api.friends() }) {
            is ApiResult.Success -> ApiResult.Success(result.data.items.map { it.toDomain() })
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun pendingRequests(): ApiResult<PendingRequests> =
        when (val result = safeApiCall(gson) { api.pendingRequests() }) {
            is ApiResult.Success -> ApiResult.Success(
                PendingRequests(
                    incoming = result.data.incoming.map { it.toDomain() },
                    outgoing = result.data.outgoing.map { it.toDomain() },
                ),
            )
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /** Dönen durum "PENDING" ya da "ACCEPTED" — karşılıklı istekte otomatik kabul olur. */
    suspend fun sendFriendRequest(targetUserId: String): ApiResult<String> =
        when (
            val result = safeApiCall(gson) { api.sendFriendRequest(FriendRequestBody(targetUserId)) }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.status)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun acceptFriendRequest(requesterId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.acceptFriendRequest(requesterId) }

    suspend fun rejectFriendRequest(requesterId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.rejectFriendRequest(requesterId) }

    suspend fun removeFriend(friendId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.removeFriend(friendId) }

    /** Dönen `status` "PENDING_SNAPSHOT" ya da "VISIBLE" — ekran ikincisi gelene
     * kadar bekleme göstergesi çizebilir (Faz S3'ün Kafka gecikmesi, ~birkaç sn). */
    suspend fun createPost(postId: String, workoutId: String, note: String): ApiResult<String> =
        when (val result = safeApiCall(gson) { api.createPost(PostCreateRequest(postId, workoutId, note)) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.status)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun deletePost(postId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.deletePost(postId) }

    suspend fun feed(cursor: String? = null): ApiResult<FeedPage> =
        when (val result = safeApiCall(gson) { api.feed(cursor) }) {
            is ApiResult.Success -> ApiResult.Success(
                FeedPage(result.data.items.map { it.toDomain() }, result.data.nextCursor),
            )
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun likePost(postId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.likePost(postId) }

    suspend fun unlikePost(postId: String): ApiResult<Unit> =
        safeApiCall(gson) { api.unlikePost(postId) }

    suspend fun addComment(
        postId: String,
        commentId: String,
        body: String,
        parentCommentId: String? = null,
    ): ApiResult<Comment> =
        when (
            val result = safeApiCall(gson) {
                api.addComment(postId, CommentCreateRequest(commentId, body, parentCommentId))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun comments(postId: String, cursor: String? = null): ApiResult<CommentPage> =
        when (val result = safeApiCall(gson) { api.comments(postId, cursor) }) {
            is ApiResult.Success -> ApiResult.Success(
                CommentPage(result.data.items.map { it.toDomain() }, result.data.nextCursor),
            )
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /** Bir üst yorumun tüm yanıtları — sayfalamasız (bkz. backend gerekçesi,
     * `social-service/migrations/008_comment_replies.sql`). */
    suspend fun fetchReplies(postId: String, commentId: String): ApiResult<List<Comment>> =
        when (val result = safeApiCall(gson) { api.fetchReplies(postId, commentId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.map { it.toDomain() })
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /** Cari HAFTANIN pazartesisi + cihazın anlık UTC farkı — `StatsRepository.
     * offsetMinutes()` ile aynı desen (§94), sunucu asla "bugün"ü kendisi hesaplamaz. */
    suspend fun weeklyLeaderboard(): ApiResult<List<LeaderboardEntry>> {
        val weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val offset = ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60
        return when (val result = safeApiCall(gson) { api.weeklyLeaderboard(weekStart.toString(), offset) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.items.map { it.toDomain() })
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
    }

    suspend fun notifications(cursor: String? = null): ApiResult<NotificationPage> =
        when (val result = safeApiCall(gson) { api.notifications(cursor) }) {
            is ApiResult.Success -> ApiResult.Success(
                NotificationPage(
                    items = result.data.items.map { it.toDomain() },
                    unreadCount = result.data.unreadCount,
                    nextCursor = result.data.nextCursor,
                ),
            )
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun markAllNotificationsRead(): ApiResult<Unit> =
        safeApiCall(gson) { api.markAllNotificationsRead() }

    // --- Meydan okuma + kudos (Faz S9) ------------------------------------------

    suspend fun createChallenge(
        challengeId: String,
        title: String,
        exerciseId: String?,
        targetReps: Int,
        startsAtEpochMs: Long,
        endsAtEpochMs: Long,
    ): ApiResult<Challenge> =
        when (
            val result = safeApiCall(gson) {
                api.createChallenge(
                    ChallengeCreateRequest(challengeId, title, exerciseId, targetReps, startsAtEpochMs, endsAtEpochMs),
                )
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun challenges(): ApiResult<List<Challenge>> =
        when (val result = safeApiCall(gson) { api.challenges() }) {
            is ApiResult.Success -> ApiResult.Success(result.data.items.map { it.toDomain() })
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun joinChallenge(challengeId: String): ApiResult<Challenge> =
        when (val result = safeApiCall(gson) { api.joinChallenge(challengeId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun giveKudos(workoutId: String): ApiResult<KudosState> =
        when (val result = safeApiCall(gson) { api.giveKudos(workoutId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun removeKudos(workoutId: String): ApiResult<KudosState> =
        when (val result = safeApiCall(gson) { api.removeKudos(workoutId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    // --- Motivasyon gönderisi (ADR 0016, Faz S12) --------------------------------

    /** `note` ve `photo` ikisi de opsiyonel ama en az biri dolu olmalı — sunucu
     * bunu 422 ile zorluyor, istemci tarafında `MotivationComposerScreen` da
     * "paylaş" butonunu ikisi de boşken devre dışı bırakır (çift savunma). */
    suspend fun createMotivationPost(
        postId: String,
        note: String,
        photoBytes: ByteArray?,
        photoContentType: String?,
    ): ApiResult<Post> {
        val idBody = postId.toRequestBody("text/plain".toMediaType())
        val noteBody = note.toRequestBody("text/plain".toMediaType())
        val photoPart = photoBytes?.let { bytes ->
            val body = bytes.toRequestBody((photoContentType ?: "image/jpeg").toMediaType())
            MultipartBody.Part.createFormData("photo", "photo", body)
        }
        return when (
            val result = safeApiCall(gson) { api.createMotivationPost(idBody, noteBody, photoPart) }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
    }

    /** Fotoğraf baytlarını döndürür — `AuthenticatedPhoto` bunu belleğe
     * çözüp (`BitmapFactory`) çizer. Arkadaşlık kontrolünden social-service
     * tarafında geçiyor (`_require_post_visible_to`), yabancı 404 alır. */
    suspend fun fetchPostPhoto(postId: String): ApiResult<ByteArray> =
        when (val result = safeApiCall(gson) { api.fetchPostPhoto(postId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.bytes())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    // --- İskelet klibi paylaşımı (ADR 0015, Faz S11) ----------------------------

    suspend fun uploadClip(postId: String, clip: com.bitirmeprojesi.trainerasistant.core.session.RepClip): ApiResult<Unit> {
        val firstFrame = clip.frames.firstOrNull()
        val request = ClipUploadRequest(
            frames = clip.frames.map { frame ->
                ClipFrameDto(
                    timestampNanos = frame.timestampNanos,
                    landmarks = frame.landmarks.entries.associate { (type, lm) ->
                        type.name to listOf(lm.x, lm.y, lm.likelihood)
                    },
                )
            },
            formErrors = clip.errors.map { it.name },
            // Kamera çözünürlüğü klip boyunca sabit — ilk kareden okunuyor.
            imageWidth = firstFrame?.imageWidth ?: 1,
            imageHeight = firstFrame?.imageHeight ?: 1,
        )
        return when (val result = safeApiCall(gson) { api.uploadClip(postId, request) }) {
            is ApiResult.Success -> ApiResult.Success(Unit)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
    }

    /** DTO'dan `RepClip`'e geri dönüşüm — `RepReplayDialog`/`ReplayCanvas`
     * doğrudan tüketebilsin diye (ADR 0015: mobil oynatıcı zaten var, S11
     * yalnızca "arkadaşımın klibi" bağlamında aynı bileşeni çalıştırıyor). */
    suspend fun fetchClipAsRepClip(
        postId: String,
    ): ApiResult<com.bitirmeprojesi.trainerasistant.core.session.RepClip> {
        return when (val result = safeApiCall(gson) { api.fetchClip(postId) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toRepClip())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
    }
}

private fun com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ClipResponseDto.toRepClip():
    com.bitirmeprojesi.trainerasistant.core.session.RepClip {
    val frames = frames.map { frameDto ->
        com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame(
            landmarks = frameDto.landmarks.mapNotNull { (name, triplet) ->
                val type = runCatching {
                    com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.valueOf(name)
                }.getOrNull() ?: return@mapNotNull null
                type to com.bitirmeprojesi.trainerasistant.core.pose.Landmark(
                    x = triplet.getOrElse(0) { 0f },
                    y = triplet.getOrElse(1) { 0f },
                    likelihood = triplet.getOrElse(2) { 0f },
                )
            }.toMap(),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
            timestampNanos = frameDto.timestampNanos,
        )
    }
    val errors = formErrors.mapNotNull { name ->
        runCatching { com.bitirmeprojesi.trainerasistant.core.pose.FormError.valueOf(name) }.getOrNull()
    }
    return com.bitirmeprojesi.trainerasistant.core.session.RepClip(repIndex = 0, frames = frames, errors = errors)
}

private fun SocialProfileDto.toDomain() = MySocialProfile(
    userId = userId,
    username = username,
    displayName = displayName,
    avatarSeed = avatarSeed,
    socialEnabled = socialEnabled,
)

private fun ProfileSummaryDto.toDomain() = SocialProfileSummary(
    userId = userId,
    username = username,
    displayName = displayName,
    avatarSeed = avatarSeed,
    relationshipStatus = relationshipStatus,
)

private fun FriendDto.toDomain() = Friend(
    userId = userId,
    username = username,
    displayName = displayName,
    avatarSeed = avatarSeed,
    sinceEpochMs = since,
)

private fun PendingRequestDto.toDomain() = PendingRequest(
    userId = userId,
    username = username,
    displayName = displayName,
    avatarSeed = avatarSeed,
    requestedAtEpochMs = requestedAt,
)

private fun PostDto.toDomain() = Post(
    id = id,
    authorUserId = author.userId,
    authorUsername = author.username,
    authorDisplayName = author.displayName,
    authorAvatarSeed = author.avatarSeed,
    postType = postType,
    workoutId = workoutId,
    note = note,
    exerciseId = exerciseId,
    totalSets = totalSets,
    totalReps = totalReps,
    repsWithErrors = repsWithErrors,
    bestSetReps = bestSetReps,
    hasPhoto = hasPhoto,
    likeCount = likeCount,
    commentCount = commentCount,
    likedByMe = likedByMe,
    hasClip = hasClip,
    createdAtEpochMs = createdAt,
)

private fun CommentDto.toDomain() = Comment(
    id = id,
    postId = postId,
    authorUserId = author.userId,
    authorUsername = author.username,
    authorDisplayName = author.displayName,
    authorAvatarSeed = author.avatarSeed,
    body = body,
    parentCommentId = parentCommentId,
    replyCount = replyCount,
    createdAtEpochMs = createdAt,
)

private fun ChallengeParticipantDto.toDomain() = ChallengeParticipant(
    userId = userId,
    username = username,
    displayName = displayName,
    avatarSeed = avatarSeed,
    progressReps = progressReps,
    isMe = isMe,
)

private fun ChallengeDto.toDomain() = Challenge(
    id = id,
    creatorId = creatorId,
    title = title,
    exerciseId = exerciseId,
    targetReps = targetReps,
    startsAtEpochMs = startsAt,
    endsAtEpochMs = endsAt,
    participants = participants.map { it.toDomain() },
)

private fun KudosResponseDto.toDomain() = KudosState(
    workoutId = workoutId,
    kudosCount = kudosCount,
    givenByMe = givenByMe,
)

private fun NotificationDto.toDomain() = NotificationItem(
    id = id,
    type = type,
    actorUserId = actor.userId,
    actorUsername = actor.username,
    actorDisplayName = actor.displayName,
    actorAvatarSeed = actor.avatarSeed,
    subjectId = subjectId,
    createdAtEpochMs = createdAt,
    read = read,
)

private fun LeaderboardEntryDto.toDomain() = LeaderboardEntry(
    rank = rank,
    userId = userId,
    username = username,
    displayName = displayName,
    avatarSeed = avatarSeed,
    isMe = isMe,
    score = score,
    totalReps = totalReps,
    cleanReps = cleanReps,
    totalSets = totalSets,
    activeDays = activeDays,
)
