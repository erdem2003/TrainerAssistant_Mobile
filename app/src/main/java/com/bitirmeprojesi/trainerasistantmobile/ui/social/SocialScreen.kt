package com.bitirmeprojesi.trainerasistantmobile.ui.social

import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import com.bitirmeprojesi.trainerasistantmobile.push.PushTarget
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Sosyal sekmesi (ADR 0014) — Figma `10 — Sosyal`.
 *
 * `social_enabled=false` ise önce kullanıcı adı alınır; sonra başlık + bölüm
 * çipleri + seçili bölüm. Akış varsayılan: arkadaş listesi durağan, akış her
 * açılışta yeni bir şey barındırma ihtimali en yüksek bölüm.
 */
@Composable
fun SocialScreen(
    modifier: Modifier = Modifier,
    viewModel: SocialViewModel = hiltViewModel(),
    onOpenChatList: () -> Unit = {},
    onOpenChat: (conversationId: String, peerUserId: String, peerDisplayName: String) -> Unit = { _, _, _ -> },
    onOpenLiveWorkout: (sessionId: String, peerUserId: String, exerciseId: String) -> Unit = { _, _, _ -> },
    onNotificationsOpened: () -> Unit = {},
    onGoToWorkouts: () -> Unit = {},
) {
    val c = HacimTheme.colors
    val profile = viewModel.myProfile
    Box(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        when {
            profile == null && viewModel.loading -> Column {
                SocialHeader({}, onOpenChatList, {})
                FeedSection(emptyList(), true, null, false, "", false, {}, {}, {}, {}, {}, {}, {}, {})
            }
            profile == null -> HacimEmptyState(
                R.drawable.ill3d_cloud_off, "Sosyal yüklenemedi.", viewModel.error ?: "Bağlantını kontrol edip tekrar dene.",
                Modifier.padding(top = 120.dp), actionLabel = "Tekrar dene", onAction = viewModel::refresh,
            )
            !profile.socialEnabled -> UsernameClaim(viewModel.claimingUsername, viewModel.usernameFieldError, viewModel::claimUsername)
            else -> SocialContent(viewModel, profile.displayName, onOpenChatList, onOpenChat, onOpenLiveWorkout, onNotificationsOpened)
        }
    }
}

@Composable
private fun SocialContent(
    viewModel: SocialViewModel,
    myName: String,
    onOpenChatList: () -> Unit,
    onOpenChat: (conversationId: String, peerUserId: String, peerDisplayName: String) -> Unit,
    onOpenLiveWorkout: (sessionId: String, peerUserId: String, exerciseId: String) -> Unit,
    onNotificationsOpened: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(SocialSection.FEED) }
    val pushTarget = PushNavigation.pending
    LaunchedEffect(pushTarget) {
        if (pushTarget == PushTarget.SocialNotifications) {
            PushNavigation.pending = null
            section = SocialSection.NOTIFICATIONS
        }
    }
    var searching by remember { mutableStateOf(false) }
    var creatingChallenge by remember { mutableStateOf(false) }

    LaunchedEffect(section) {
        when (section) {
            SocialSection.FEED -> if (viewModel.feed.isEmpty()) viewModel.loadFeed(reset = true)
            SocialSection.LEADERBOARD -> if (viewModel.leaderboard.isEmpty()) viewModel.loadLeaderboard()
            SocialSection.CHALLENGES -> if (viewModel.challenges.isEmpty()) viewModel.loadChallenges()
            SocialSection.NOTIFICATIONS -> { viewModel.openNotifications(); onNotificationsOpened() }
            SocialSection.FRIENDS -> Unit
        }
    }
    LaunchedEffect(viewModel.creatingChallenge) { if (!viewModel.creatingChallenge) creatingChallenge = false }

    val openChat: (String, String) -> Unit = { userId, name -> viewModel.startChat(userId) { id -> onOpenChat(id, userId, name) } }
    // v1: egzersiz seçici yok, davet şınavla gider — kanıtlanması gereken canlı sayaç senkronu.
    val coWorkout: (String) -> Unit = { userId ->
        viewModel.startLiveWorkout(userId, WorkoutRecord.PUSH_UP) { id -> onOpenLiveWorkout(id, userId, WorkoutRecord.PUSH_UP) }
    }
    val photo: @Composable (Post) -> Unit = { post -> PostPhoto(post.id, viewModel, Modifier.fillMaxWidth()) }

    Column(Modifier.fillMaxSize()) {
        SocialHeader(
            onSearch = { section = SocialSection.FRIENDS; searching = true },
            onMessages = onOpenChatList,
            onCompose = viewModel::openMotivationComposer,
        )
        SocialSectionChips(
            section, { section = it; if (it != SocialSection.FRIENDS) searching = false },
            buildSet {
                if (viewModel.incomingRequests.isNotEmpty()) add(SocialSection.FRIENDS)
                if (viewModel.notifications.any { !it.read }) add(SocialSection.NOTIFICATIONS)
            },
        )
        val error = viewModel.error
        if (error != null && !searching) {
            HacimBanner(
                HacimBannerType.Error, "Bir şey ters gitti", error,
                Modifier.padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.xs),
                onClose = viewModel::dismissError,
            )
        }
        val body = Modifier.weight(1f)
        when (section) {
            SocialSection.FEED -> FeedSection(
                viewModel.feed, viewModel.feedLoading, viewModel.feedError, viewModel.feedNextCursor != null, myName, viewModel.loadingClip,
                onCompose = viewModel::openMotivationComposer,
                onFindFriends = { section = SocialSection.FRIENDS; searching = true },
                onRetry = { viewModel.loadFeed(reset = true) },
                onLoadMore = { viewModel.loadFeed(reset = false) },
                onLike = viewModel::toggleLike,
                onOpen = viewModel::openPostDetail,
                onPlayClip = { viewModel.playClip(it.id) },
                onOpenAuthor = { viewModel.openProfile(it.authorUserId) },
                modifier = body, photo = photo,
                myUserId = viewModel.myProfile?.userId,
                onDelete = viewModel::deletePost,
            )
            SocialSection.FRIENDS -> if (searching) SearchSection(
                viewModel.searchQuery, viewModel.searchResults, viewModel.sendingRequestTo, viewModel.error,
                onQueryChange = viewModel::onSearchQueryChange,
                onClose = { searching = false; viewModel.onSearchQueryChange("") },
                onAdd = { p -> if (p.relationshipStatus == "PENDING_INCOMING") viewModel.acceptRequest(p.userId) else viewModel.sendFriendRequest(p.userId) },
                onRetry = { if (viewModel.lastFailedRequestTo != null) viewModel.retryFailedRequest() else viewModel.dismissError() },
                onOpenProfile = viewModel::openProfile,
                modifier = body,
            ) else FriendsSection(
                viewModel.incomingRequests, viewModel.friends,
                onAccept = { viewModel.acceptRequest(it.userId) },
                onReject = { viewModel.rejectRequest(it.userId) },
                onOpenSearch = { searching = true },
                onMessage = { openChat(it.userId, it.displayName) },
                onCoWorkout = { coWorkout(it.userId) },
                onOpenProfile = viewModel::openProfile,
                modifier = body,
            )
            SocialSection.LEADERBOARD -> Column(body) {
                // Lig varsayılan: arkadaşı olmayan yeni kullanıcı da hemen yarışır.
                var friendsBoard by rememberSaveable { mutableStateOf(false) }
                Row(
                    Modifier.padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
                ) {
                    HacimChip("Lig", selected = !friendsBoard, onClick = { friendsBoard = false })
                    HacimChip("Arkadaşlar", selected = friendsBoard, onClick = { friendsBoard = true })
                }
                if (friendsBoard) {
                    LeaderboardSection(
                        viewModel.leaderboard, viewModel.leaderboardLoading, viewModel.leaderboardError,
                        onRetry = viewModel::loadLeaderboard,
                        onFindFriends = { section = SocialSection.FRIENDS; searching = true },
                        onOpenProfile = viewModel::openProfile,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LeagueSection(onOpenProfile = viewModel::openProfile, modifier = Modifier.weight(1f))
                }
            }
            SocialSection.CHALLENGES -> ChallengesSection(
                viewModel.challenges, viewModel.challengesLoading, viewModel.challengesError,
                onCreate = { creatingChallenge = true }, onRetry = viewModel::loadChallenges, modifier = body,
            )
            SocialSection.NOTIFICATIONS -> NotificationsSection(
                viewModel.notifications, viewModel.freshNotificationIds,
                viewModel.incomingRequests.map { it.userId }.toSet(),
                viewModel.notificationsLoading, viewModel.notificationsError,
                onAccept = viewModel::acceptRequest,
                onReject = viewModel::rejectRequest,
                onRetry = viewModel::openNotifications,
                onOpen = { n -> viewModel.feed.firstOrNull { it.id == n.subjectId }?.let(viewModel::openPostDetail) },
                modifier = body,
            )
        }
    }

    if (creatingChallenge) {
        CreateChallengeSheet(
            viewModel.creatingChallenge,
            onCreate = { title, exercise, target, days -> viewModel.createChallenge(title, exercise, target, days) },
            onDismiss = { creatingChallenge = false },
        )
    }

    viewModel.openedProfile?.let { p ->
        val friend = viewModel.friends.firstOrNull { it.userId == p.userId }
        val self = p.userId == viewModel.myProfile?.userId
        HacimFullScreenDialog(viewModel::closeProfile, lightBars = true) {
            UserProfileContent(
                UserProfileUi(
                    userId = p.userId,
                    displayName = p.displayName.ifBlank { friend?.displayName ?: "…" },
                    username = p.username.ifBlank { friend?.username.orEmpty() },
                    relationship = when {
                        self -> "SELF"
                        friend != null -> "FRIENDS"
                        else -> p.relationshipStatus ?: "NONE"
                    },
                    friendsSince = friend?.sinceEpochMs,
                    week = viewModel.leaderboard.firstOrNull { it.userId == p.userId },
                    posts = viewModel.feed.filter { it.authorUserId == p.userId },
                ),
                sending = p.userId in viewModel.sendingRequestTo,
                loadingClip = viewModel.loadingClip,
                onBack = viewModel::closeProfile,
                onMessage = { openChat(p.userId, p.displayName) },
                onCoWorkout = { coWorkout(p.userId) },
                onAddFriend = { if (p.relationshipStatus == "PENDING_INCOMING") viewModel.acceptRequest(p.userId) else viewModel.sendFriendRequest(p.userId) },
                onRemoveFriend = { viewModel.removeFriend(p.userId) },
                onLike = viewModel::toggleLike,
                onOpenPost = viewModel::openPostDetail,
                onPlayClip = { viewModel.playClip(it.id) },
                photo = photo,
            )
        }
    }

    // ADR 0015 — iskelet klibi: antrenman ekranındaki oynatıcının aynısı.
    viewModel.playingClip?.let { clip ->
        com.bitirmeprojesi.trainerasistantmobile.camera.RepReplayDialog(clip = clip, mirrorX = false, onDismiss = viewModel::dismissClip)
    }
    if (viewModel.motivationComposerOpen) {
        MotivationComposerScreen(
            posting = viewModel.postingMotivation,
            error = viewModel.motivationError,
            myName = myName,
            onSubmit = viewModel::postMotivation,
            onDismiss = viewModel::dismissMotivationComposer,
        )
    }
    viewModel.openPostDetail?.let { PostDetailDialog(viewModel, photo) }
}

/** İlk giriş: kullanıcı adı + görünen ad (sosyal bir kez açılır). */
@Composable
private fun UsernameClaim(claiming: Boolean, fieldError: String?, onClaim: (username: String, displayName: String) -> Unit) {
    val c = HacimTheme.colors
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.x2xl),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Text("Sosyali aç", style = HacimType.h1, color = c.textPrimary)
        Text(
            "Arkadaş ekle, antrenmanını paylaş, haftalık yarışa katıl. Kullanıcı adınla aranabilirsin.",
            style = HacimType.bodyM, color = c.textSecondary,
        )
        HacimTextField(username, { username = it.trim().lowercase() }, "Kullanıcı adı", placeholder = "ornek_ad", leadingIcon = HacimIcons.User, isError = fieldError != null, helper = fieldError)
        HacimTextField(displayName, { displayName = it }, "Görünen ad", placeholder = "Adın Soyadın", leadingIcon = HacimIcons.Edit)
        HacimButton(
            "Sosyali aç", { onClaim(username, displayName.trim()) }, Modifier.fillMaxWidth(),
            enabled = username.length >= 3 && displayName.isNotBlank(), loading = claiming,
        )
    }
}
