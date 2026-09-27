package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Challenge
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Comment
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Friend
import com.bitirmeprojesi.trainerasistantmobile.data.repository.LeaderboardEntry
import com.bitirmeprojesi.trainerasistantmobile.data.repository.MySocialProfile
import com.bitirmeprojesi.trainerasistantmobile.data.repository.NotificationItem
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PendingRequest
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialProfileSummary
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Sosyal sekmesinin durumu (ADR 0014, Faz S2).
 *
 * NEDEN [com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel]'E
 * EKLENMEDI: kabuk ViewModel'i antrenman/profil/plan verisini tutuyor — sosyal
 * graf bambaşka bir kaynak (`social-service`) ve bambaşka bir yaşam döngüsü
 * (arkadaşlık isteği kabul etmek antrenman ekranını hiç etkilemiyor). Aynı
 * ayrım `ScheduleViewModel`'de zaten var.
 */
@HiltViewModel
class SocialViewModel @Inject constructor(
    private val repository: SocialRepository,
    private val chatRepository: ChatRepository,
) : ViewModel() {

    var myProfile by mutableStateOf<MySocialProfile?>(null)
        private set

    var friends by mutableStateOf<List<Friend>>(emptyList())
        private set

    var incomingRequests by mutableStateOf<List<PendingRequest>>(emptyList())
        private set

    var outgoingRequests by mutableStateOf<List<PendingRequest>>(emptyList())
        private set

    var searchQuery by mutableStateOf("")
        private set

    var searchResults by mutableStateOf<List<SocialProfileSummary>>(emptyList())
        private set

    var loading by mutableStateOf(false)
        private set

    var claimingUsername by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    /** Kullanıcı adı çakışması gibi ALANA ÖZEL hatalar — genel `error`'dan ayrı,
     * çünkü kullanıcı adı formunda gösterilmesi gerekiyor, banner'da değil. */
    var usernameFieldError by mutableStateOf<String?>(null)
        private set

    // --- Feed (Faz S4) --------------------------------------------------------

    var feed = mutableStateListOf<Post>()
        private set
    var feedNextCursor by mutableStateOf<String?>(null)
        private set
    var feedLoading by mutableStateOf(false)
        private set
    var feedError by mutableStateOf<String?>(null)
        private set

    // --- Gönderi detayı / yoruma yorum (Faz S13, "Twitter tarzı") ---------------
    //
    // ★ ESKİ HALİ, DEĞİŞTİRİLDİ (2026-08-26) ★ Önceden yorumlar `PostCard`
    // İÇİNDE aç/kapa bir bölümdü ve tek seferde ilk sayfa kadar gösterirdi.
    // Sahip "Twitter'daki gibi gönderiye basınca TÜM yorumları görebilsin,
    // yoruma yorum da olsun" istedi — bu artık ayrı bir tam ekran diyalog
    // (`PostDetailDialog`), sayfalama + yanıt ağacı burada yönetiliyor.

    var openPostDetail by mutableStateOf<Post?>(null)
        private set
    var detailComments = mutableStateListOf<Comment>()
        private set
    var detailCommentsLoading by mutableStateOf(false)
        private set
    var detailCommentsError by mutableStateOf<String?>(null)
        private set
    var detailNextCursor by mutableStateOf<String?>(null)
        private set
    var postingDetailComment by mutableStateOf(false)
        private set

    /** `commentId -> yanıtlar` — yalnızca AÇILMIŞ (tıklanmış) yorumlar burada
     * anahtar taşır; harita `null` değil de anahtarın YOKLUĞU "henüz
     * yüklenmedi/kapalı" anlamına geliyor (bkz. `toggleReplies`). */
    private val repliesByComment = mutableStateMapOf<String, List<Comment>>()
    private var repliesLoadingIds by mutableStateOf<Set<String>>(emptySet())

    /** Yanıt yazılan yorum — doluysa composer "X'e yanıt yaz" gösterir,
     * gönderilen yorum `parent_comment_id` taşır. */
    var replyingTo by mutableStateOf<Comment?>(null)
        private set

    // --- İskelet klibi oynatma (ADR 0015, Faz S11) ------------------------------
    // Aynı sebeple TEK seferde en fazla bir klip: `RepReplayDialog` zaten tam
    // ekran bir diyalog, aynı anda ikinci bir oynatıcı anlamsız.

    var playingClip by mutableStateOf<com.bitirmeprojesi.trainerasistant.core.session.RepClip?>(null)
        private set
    var loadingClip by mutableStateOf(false)
        private set

    // --- Haftalık skor tablosu (Faz S5) ----------------------------------------

    var leaderboard = mutableStateListOf<LeaderboardEntry>()
        private set
    var leaderboardLoading by mutableStateOf(false)
        private set
    var leaderboardError by mutableStateOf<String?>(null)
        private set

    // --- Bildirimler (Faz S8) ---------------------------------------------------

    var notifications = mutableStateListOf<NotificationItem>()
        private set
    var notificationsLoading by mutableStateOf(false)
        private set
    var notificationsError by mutableStateOf<String?>(null)
        private set

    // --- Meydan okuma (Faz S9) ---------------------------------------------

    var challenges = mutableStateListOf<Challenge>()
        private set
    var challengesLoading by mutableStateOf(false)
        private set
    var challengesError by mutableStateOf<String?>(null)
        private set
    var creatingChallenge by mutableStateOf(false)
        private set

    // --- Motivasyon gönderisi (ADR 0016, Faz S12) --------------------------------

    var motivationComposerOpen by mutableStateOf(false)
        private set
    var postingMotivation by mutableStateOf(false)
        private set
    var motivationError by mutableStateOf<String?>(null)
        private set

    /** `postId -> baytlar`. `mutableStateMapOf` yerine düz `Map` YETERLİ
     * olurdu ama `PostPhoto`'nun `photoFor` okuması recomposition'a katılmalı
     * — sunucudan geldiğinde ekran kendiliğinden güncellensin diye. */
    private val photoCache = mutableStateMapOf<String, ByteArray>()
    private val photoLoading = mutableSetOf<String>()

    init {
        refresh()
    }

    fun refresh() {
        loading = true
        viewModelScope.launch {
            when (val result = repository.myProfile()) {
                is ApiResult.Success -> {
                    myProfile = result.data
                    if (result.data.socialEnabled) loadSocialGraph()
                }
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            loading = false
        }
    }

    private fun loadSocialGraph() {
        if (notifications.isEmpty()) loadNotifications()
        viewModelScope.launch {
            when (val result = repository.friends()) {
                is ApiResult.Success -> friends = result.data
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
        }
        viewModelScope.launch {
            when (val result = repository.pendingRequests()) {
                is ApiResult.Success -> {
                    incomingRequests = result.data.incoming
                    outgoingRequests = result.data.outgoing
                }
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
        }
    }

    fun claimUsername(username: String, displayName: String) {
        if (claimingUsername) return
        claimingUsername = true
        usernameFieldError = null
        viewModelScope.launch {
            when (val result = repository.claimUsername(username, displayName)) {
                is ApiResult.Success -> {
                    myProfile = result.data
                    loadSocialGraph()
                }
                // 409 — kullanıcı adı alınmış ya da soğuma listesinde. Bu, formun
                // KENDİ hatası: banner değil, alanın altında gösterilir.
                is ApiResult.Failure -> usernameFieldError = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
            claimingUsername = false
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery = query
        if (query.length < 2) {
            searchResults = emptyList()
            return
        }
        viewModelScope.launch {
            when (val result = repository.search(query)) {
                // Yazma devam ederken gecikmiş bir yanıt gelirse ATILIR — yoksa
                // eski sorgunun sonucu ekranda yeni sorgunun altında kalırdı.
                is ApiResult.Success -> if (query == searchQuery) searchResults = result.data
                is ApiResult.Failure -> Unit // arama hatası sessiz — kullanıcı yazmaya devam ediyor
                is ApiResult.NetworkError -> Unit
            }
        }
    }

    /** İstek gönderilirken tekrar tıklanmasın diye — aynı zamanda satırın
     * "Ekle" butonunu geçici olarak devre dışı bırakmak için UI'a sızdırılıyor. */
    var sendingRequestTo by mutableStateOf<Set<String>>(emptySet())
        private set

    /** ★ GERÇEK BUG, DÜZELTİLDİ (2026-08-26) ★ Önceden `Failure` dalı `Unit`
     * idi — sunucu hata döndürdüğünde (kendine istek, zaten arkadaş vb.)
     * kullanıcıya HİÇBİR geri bildirim gitmiyordu, "Ekle"ye basmak görünürde
     * "çalışmıyor" gibi duruyordu. Artık (a) başarı sonucu ARAMA satırına
     * anında yansıyor (relationshipStatus güncellenir, buton "İstek
     * gönderildi"ye döner) — `loadSocialGraph()`'ın tamamlanmasını beklemeye
     * gerek yok, (b) hata `error` banner'ında görünür oluyor. */
    /** Son başarısız isteğin hedefi — arama ekranındaki "Tekrar dene" bunu yeniden gönderir. */
    var lastFailedRequestTo by mutableStateOf<String?>(null)
        private set

    fun retryFailedRequest() {
        val target = lastFailedRequestTo ?: return
        error = null
        lastFailedRequestTo = null
        sendFriendRequest(target)
    }

    fun sendFriendRequest(targetUserId: String) {
        if (targetUserId in sendingRequestTo) return
        sendingRequestTo = sendingRequestTo + targetUserId
        viewModelScope.launch {
            when (val result = repository.sendFriendRequest(targetUserId)) {
                is ApiResult.Success -> {
                    val newStatus = if (result.data == "ACCEPTED") "FRIENDS" else "PENDING_OUTGOING"
                    searchResults = searchResults.map {
                        if (it.userId == targetUserId) it.copy(relationshipStatus = newStatus) else it
                    }
                    openedProfile = openedProfile?.let { if (it.userId == targetUserId) it.copy(relationshipStatus = newStatus) else it }
                    loadSocialGraph()
                }
                is ApiResult.Failure -> { error = result.message; lastFailedRequestTo = targetUserId }
                is ApiResult.NetworkError -> { error = NETWORK_MESSAGE; lastFailedRequestTo = targetUserId }
            }
            sendingRequestTo = sendingRequestTo - targetUserId
        }
    }

    fun acceptRequest(requesterId: String) {
        openedProfile = openedProfile?.let { if (it.userId == requesterId) it.copy(relationshipStatus = "FRIENDS") else it }
        viewModelScope.launch {
            repository.acceptFriendRequest(requesterId)
            loadSocialGraph()
        }
    }

    fun rejectRequest(requesterId: String) {
        openedProfile = openedProfile?.let { if (it.userId == requesterId) it.copy(relationshipStatus = "NONE") else it }
        viewModelScope.launch {
            repository.rejectFriendRequest(requesterId)
            loadSocialGraph()
        }
    }

    fun removeFriend(friendId: String) {
        openedProfile = openedProfile?.let { if (it.userId == friendId) it.copy(relationshipStatus = "NONE") else it }
        viewModelScope.launch {
            repository.removeFriend(friendId)
            loadSocialGraph()
        }
    }

    /** Açık kullanıcı profili (Figma 46:1456). `null` = kapalı. */
    var openedProfile by mutableStateOf<SocialProfileSummary?>(null)
        private set

    fun openProfile(userId: String) {
        val known = friends.firstOrNull { it.userId == userId }?.let { SocialProfileSummary(it.userId, it.username, it.displayName, it.avatarSeed, "FRIENDS") }
            ?: searchResults.firstOrNull { it.userId == userId }
            ?: incomingRequests.firstOrNull { it.userId == userId }?.let { SocialProfileSummary(it.userId, it.username, it.displayName, it.avatarSeed, "PENDING_INCOMING") }
            ?: feed.firstOrNull { it.authorUserId == userId }?.let { SocialProfileSummary(it.authorUserId, it.authorUsername, it.authorDisplayName, it.authorAvatarSeed) }
        openedProfile = known ?: SocialProfileSummary(userId, "", "", userId)
        if (leaderboard.isEmpty()) loadLeaderboard()
        viewModelScope.launch {
            val result = repository.profile(userId)
            if (result is ApiResult.Success && openedProfile?.userId == userId) {
                openedProfile = result.data.let { fresh -> if (fresh.relationshipStatus == null) fresh.copy(relationshipStatus = known?.relationshipStatus) else fresh }
            }
        }
    }

    fun closeProfile() {
        openedProfile = null
    }

    fun dismissError() {
        error = null
    }

    // --- Feed --------------------------------------------------------------

    /** `reset=true` baştan yükler (sekmeye ilk giriş, pull-to-refresh);
     * `reset=false` `feedNextCursor` ile bir sonraki sayfayı ekler. */
    fun loadFeed(reset: Boolean) {
        if (feedLoading) return
        val cursor = if (reset) null else feedNextCursor
        if (!reset && cursor == null) return // sayfa bitti
        feedLoading = true
        if (reset) feedError = null

        viewModelScope.launch {
            when (val result = repository.feed(cursor)) {
                is ApiResult.Success -> {
                    if (reset) feed.clear()
                    feed.addAll(result.data.items)
                    feedNextCursor = result.data.nextCursor
                    feedError = null
                }
                is ApiResult.Failure -> feedError = result.message
                is ApiResult.NetworkError -> feedError = NETWORK_MESSAGE
            }
            feedLoading = false
        }
    }

    fun toggleLike(post: Post) {
        val index = feed.indexOfFirst { it.id == post.id }
        if (index == -1) return
        // ★ İYİMSER GÜNCELLEME ★ Kalp anında dolar/boşalır — sunucu yanıtını
        // beklemek dokunuşu gecikmeli hissettirirdi. Başarısız olursa geri alınır.
        val optimistic = post.copy(
            likedByMe = !post.likedByMe,
            likeCount = post.likeCount + if (post.likedByMe) -1 else 1,
        )
        feed[index] = optimistic

        viewModelScope.launch {
            val result = if (post.likedByMe) repository.unlikePost(post.id) else repository.likePost(post.id)
            if (result is ApiResult.Failure || result is ApiResult.NetworkError) {
                val current = feed.indexOfFirst { it.id == post.id }
                if (current != -1) feed[current] = post // geri al
            }
        }
    }

    /** Kendi gönderini siler. İyimser: kart hemen kalkar, hata olursa geri gelir. */
    fun deletePost(post: Post) {
        val index = feed.indexOfFirst { it.id == post.id }
        if (index == -1) return
        feed.removeAt(index)
        viewModelScope.launch {
            val result = repository.deletePost(post.id)
            if (result is ApiResult.Failure || result is ApiResult.NetworkError) {
                feed.add(index.coerceAtMost(feed.size), post)
                feedError = if (result is ApiResult.Failure) result.message else NETWORK_MESSAGE
            }
        }
    }

    /** Gönderiye dokununca açılır — TÜM (sayfalanmış) üst seviye yorumları yükler. */
    fun openPostDetail(post: Post) {
        openPostDetail = post
        detailComments.clear()
        detailNextCursor = null
        detailCommentsError = null
        replyingTo = null
        repliesByComment.clear()
        loadDetailComments(reset = true)
    }

    fun closePostDetail() {
        openPostDetail = null
        replyingTo = null
    }

    fun loadDetailComments(reset: Boolean) {
        val post = openPostDetail ?: return
        if (detailCommentsLoading) return
        val cursor = if (reset) null else detailNextCursor
        if (!reset && cursor == null) return
        detailCommentsLoading = true
        if (reset) detailCommentsError = null

        viewModelScope.launch {
            when (val result = repository.comments(post.id, cursor)) {
                is ApiResult.Success -> {
                    if (reset) detailComments.clear()
                    detailComments.addAll(result.data.items)
                    detailNextCursor = result.data.nextCursor
                    detailCommentsError = null
                }
                is ApiResult.Failure -> detailCommentsError = result.message
                is ApiResult.NetworkError -> detailCommentsError = NETWORK_MESSAGE
            }
            detailCommentsLoading = false
        }
    }

    fun repliesFor(commentId: String): List<Comment>? = repliesByComment[commentId]

    fun isLoadingReplies(commentId: String): Boolean = commentId in repliesLoadingIds

    /** Kapalıysa yükleyip açar, açıksa kapatır (harita anahtarını siler) —
     * `repliesByComment`'te anahtarın VARLIĞI "açık" demek, boş liste de dahil. */
    fun toggleReplies(commentId: String) {
        if (repliesByComment.containsKey(commentId)) {
            repliesByComment.remove(commentId)
            return
        }
        val post = openPostDetail ?: return
        if (commentId in repliesLoadingIds) return
        repliesLoadingIds = repliesLoadingIds + commentId
        viewModelScope.launch {
            when (val result = repository.fetchReplies(post.id, commentId)) {
                is ApiResult.Success -> repliesByComment[commentId] = result.data
                is ApiResult.Failure -> Unit
                is ApiResult.NetworkError -> Unit
            }
            repliesLoadingIds = repliesLoadingIds - commentId
        }
    }

    fun startReplyTo(comment: Comment) {
        replyingTo = comment
    }

    fun cancelReply() {
        replyingTo = null
    }

    /** [replyingTo] doluysa gönderilen yorum ona yanıt olur (parent_comment_id
     * taşır) — composer'da "X'e yanıt yaz" göstergesi bununla senkron. */
    fun submitDetailComment(body: String) {
        val post = openPostDetail ?: return
        if (postingDetailComment) return
        val parent = replyingTo
        postingDetailComment = true

        viewModelScope.launch {
            when (
                val result = repository.addComment(post.id, UUID.randomUUID().toString(), body, parent?.id)
            ) {
                is ApiResult.Success -> {
                    if (parent == null) {
                        detailComments.add(0, result.data)
                    } else {
                        val existing = repliesByComment[parent.id]
                        if (existing != null) repliesByComment[parent.id] = existing + result.data
                        val parentIndex = detailComments.indexOfFirst { it.id == parent.id }
                        if (parentIndex != -1) {
                            detailComments[parentIndex] =
                                detailComments[parentIndex].copy(replyCount = detailComments[parentIndex].replyCount + 1)
                        }
                    }
                    replyingTo = null
                    detailCommentsError = null
                    openPostDetail = openPostDetail?.copy(commentCount = openPostDetail!!.commentCount + 1)
                    val feedIndex = feed.indexOfFirst { it.id == post.id }
                    if (feedIndex != -1) feed[feedIndex] = feed[feedIndex].copy(commentCount = feed[feedIndex].commentCount + 1)
                }
                is ApiResult.Failure -> detailCommentsError = result.message
                is ApiResult.NetworkError -> detailCommentsError = NETWORK_MESSAGE
            }
            postingDetailComment = false
        }
    }

    // --- Motivasyon gönderisi -------------------------------------------------

    fun openMotivationComposer() {
        motivationError = null
        motivationComposerOpen = true
    }

    fun dismissMotivationComposer() {
        if (postingMotivation) return
        motivationComposerOpen = false
        motivationError = null
    }

    /** [photoBytes]/[photoContentType] ikisi de null olabilir (metin-only) ama
     * ikisi de dolu ya da ikisi de null gelmeli — çağıran taraf (composer
     * ekranı) bunu garanti eder. Başarılı olursa yeni gönderi feed'in EN
     * BAŞINA eklenir (sunucudan tekrar çekmeye gerek yok, VISIBLE hemen). */
    fun postMotivation(note: String, photoBytes: ByteArray?, photoContentType: String?) {
        if (postingMotivation) return
        postingMotivation = true
        motivationError = null

        viewModelScope.launch {
            when (
                val result = repository.createMotivationPost(
                    UUID.randomUUID().toString(), note, photoBytes, photoContentType,
                )
            ) {
                is ApiResult.Success -> {
                    feed.add(0, result.data)
                    motivationComposerOpen = false
                }
                is ApiResult.Failure -> motivationError = result.message
                is ApiResult.NetworkError -> motivationError = NETWORK_MESSAGE
            }
            postingMotivation = false
        }
    }

    fun photoFor(postId: String): ByteArray? = photoCache[postId]

    fun loadPhotoIfNeeded(postId: String) {
        if (photoCache.containsKey(postId) || postId in photoLoading) return
        photoLoading += postId
        viewModelScope.launch {
            when (val result = repository.fetchPostPhoto(postId)) {
                is ApiResult.Success -> photoCache[postId] = result.data
                // Sessiz — `PostPhoto` yalnızca yüklenmiş durumda kalır, ayrı
                // bir hata bandı feed akışında gürültü olurdu (klip oynatma
                // butonuyla aynı disiplin).
                is ApiResult.Failure -> Unit
                is ApiResult.NetworkError -> Unit
            }
            photoLoading -= postId
        }
    }

    // --- İskelet klibi oynatma ---------------------------------------------

    fun playClip(postId: String) {
        if (loadingClip) return
        loadingClip = true
        viewModelScope.launch {
            when (val result = repository.fetchClipAsRepClip(postId)) {
                is ApiResult.Success -> playingClip = result.data
                // Sessiz — buton her zaman tekrar denenebilir, ayrı bir hata
                // bandı bu ikincil bir eylem için gereksiz gürültü olurdu.
                is ApiResult.Failure -> Unit
                is ApiResult.NetworkError -> Unit
            }
            loadingClip = false
        }
    }

    fun dismissClip() {
        playingClip = null
    }

    // --- Skor tablosu --------------------------------------------------------

    fun loadLeaderboard() {
        if (leaderboardLoading) return
        leaderboardLoading = true
        leaderboardError = null

        viewModelScope.launch {
            when (val result = repository.weeklyLeaderboard()) {
                is ApiResult.Success -> {
                    leaderboard.clear()
                    leaderboard.addAll(result.data)
                }
                is ApiResult.Failure -> leaderboardError = result.message
                is ApiResult.NetworkError -> leaderboardError = NETWORK_MESSAGE
            }
            leaderboardLoading = false
        }
    }

    /** Faz S7: bir arkadaşa canlı ortak antrenman daveti gönder. [onReady]
     * yeni üretilen `session_id` ile çağrılır — ekran bunu navigasyona verir
     * ve kendi tarafında oturuma "katılmış" sayılır (bkz. CoWorkoutViewModel). */
    fun startLiveWorkout(peerUserId: String, exerciseId: String, onReady: (sessionId: String) -> Unit) {
        viewModelScope.launch {
            when (val result = chatRepository.inviteLiveSession(peerUserId, exerciseId)) {
                is ApiResult.Success -> onReady(result.data)
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
        }
    }

    /** Faz S6: bir arkadaşla sohbet aç. `chat-service` konuşmayı yoksa
     * oluşturur (get-or-create, idempotent) — [onReady] konuşma id'siyle
     * çağrılır, ekran onu navigasyona verir. */
    fun startChat(peerUserId: String, onReady: (conversationId: String) -> Unit) {
        viewModelScope.launch {
            when (val result = chatRepository.createConversation(peerUserId)) {
                is ApiResult.Success -> onReady(result.data.id)
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
            }
        }
    }

    // --- Bildirimler ---------------------------------------------------------

    fun loadNotifications() {
        if (notificationsLoading) return
        notificationsLoading = true
        notificationsError = null

        viewModelScope.launch {
            when (val result = repository.notifications()) {
                is ApiResult.Success -> {
                    notifications.clear()
                    notifications.addAll(result.data.items)
                }
                is ApiResult.Failure -> notificationsError = result.message
                is ApiResult.NetworkError -> notificationsError = NETWORK_MESSAGE
            }
            notificationsLoading = false
        }
    }

    /** Bildirimler bölümü açıldığında çağrılır. Sunucudaki `read_at`
     * ANINDA yazılır; yerel liste de aynı anda güncellenir ki kullanıcı
     * "okundu" durumunun sunucudan geri gelmesini beklemesin. */
    /** Bu ziyarette okunmamış olarak görülen bildirimler — "Yeni" başlığı altında kalır. */
    var freshNotificationIds by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Bildirimler bölümü açıldı: liste yoksa önce yükle, SONRA okundu işaretle. */
    fun openNotifications() {
        viewModelScope.launch {
            if (notifications.isEmpty()) {
                notificationsLoading = true
                when (val result = repository.notifications()) {
                    is ApiResult.Success -> { notifications.clear(); notifications.addAll(result.data.items) }
                    is ApiResult.Failure -> notificationsError = result.message
                    is ApiResult.NetworkError -> notificationsError = NETWORK_MESSAGE
                }
                notificationsLoading = false
            }
            markAllNotificationsRead()
        }
    }

    fun markAllNotificationsRead() {
        freshNotificationIds = notifications.filter { !it.read }.map { it.id }.toSet()
        if (notifications.none { !it.read }) return
        for (i in notifications.indices) {
            if (!notifications[i].read) notifications[i] = notifications[i].copy(read = true)
        }
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    // --- Meydan okuma ----------------------------------------------------------

    fun loadChallenges() {
        if (challengesLoading) return
        challengesLoading = true
        challengesError = null

        viewModelScope.launch {
            when (val result = repository.challenges()) {
                is ApiResult.Success -> {
                    challenges.clear()
                    challenges.addAll(result.data)
                }
                is ApiResult.Failure -> challengesError = result.message
                is ApiResult.NetworkError -> challengesError = NETWORK_MESSAGE
            }
            challengesLoading = false
        }
    }

    fun createChallenge(title: String, exerciseId: String?, targetReps: Int, durationDays: Int) {
        if (creatingChallenge) return
        creatingChallenge = true
        challengesError = null

        val startsAt = System.currentTimeMillis()
        val endsAt = startsAt + durationDays * 24L * 60 * 60 * 1000

        viewModelScope.launch {
            when (
                val result = repository.createChallenge(
                    java.util.UUID.randomUUID().toString(), title, exerciseId, targetReps, startsAt, endsAt,
                )
            ) {
                is ApiResult.Success -> challenges.add(0, result.data)
                is ApiResult.Failure -> challengesError = result.message
                is ApiResult.NetworkError -> challengesError = NETWORK_MESSAGE
            }
            creatingChallenge = false
        }
    }

    private companion object {
        const val NETWORK_MESSAGE = "Bağlantı kurulamadı."
    }
}
