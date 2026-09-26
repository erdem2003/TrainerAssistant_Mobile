package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Friend
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PendingRequest
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialProfileSummary
import com.bitirmeprojesi.trainerasistantmobile.ui.components.InitialsAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ScreenHeader
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.SectionTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Sosyal sekmesi (ADR 0014, Faz S2).
 *
 * ★ İKİ DURUM, TEK EKRAN ★ `social_enabled=false` ise kullanıcı adı alma
 * kartı gösterilir; `true` ise arkadaş listesi + istekler + arama. Ayrı bir
 * ekrana yönlendirmek yerine aynı sekmede tutuluyor — sosyali açmak tek
 * seferlik bir eşik, ayrı bir gezinme hedefi olmayı hak etmiyor.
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
    val profile = viewModel.myProfile

    Box(modifier = modifier.fillMaxSize().background(NabizColors.Background)) {
        when {
            viewModel.loading && profile == null -> CircularProgressIndicator(
                color = NabizColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            // ★ GERÇEK BUG, DÜZELTİLDİ (2026-08-26) ★ `refresh()` başarısız
            // olursa (ağ hatası, sunucuya ulaşılamıyor) `loading=false` ve
            // `profile=null` kalıyordu — bu durumu kontrol eden bir dal
            // HİÇ yoktu, ekran tamamen boş (yalnızca `NabizColors.Background`)
            // kalıyordu. Kullanıcı bunu "siyah ekran" olarak bildirdi.
            profile == null -> Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = viewModel.error ?: "Profil alınamadı.",
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Tekrar dene",
                    color = NabizColors.Accent,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = viewModel::refresh),
                )
            }

            !profile.socialEnabled -> UsernameClaimCard(
                claiming = viewModel.claimingUsername,
                fieldError = viewModel.usernameFieldError,
                onClaim = viewModel::claimUsername,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
            )

            else -> SocialContent(
                viewModel = viewModel,
                onOpenChatList = onOpenChatList,
                onOpenChat = onOpenChat,
                onOpenLiveWorkout = onOpenLiveWorkout,
                onNotificationsOpened = onNotificationsOpened,
                onGoToWorkouts = onGoToWorkouts,
            )
        }
    }
}

@Composable
private fun UsernameClaimCard(
    claiming: Boolean,
    fieldError: String?,
    onClaim: (username: String, displayName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Sosyali aç",
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 24.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Arkadaş ekle, antrenmanını paylaş, haftalık skor tablosunda yarış. " +
                "Kullanıcı adın ve profilin yalnızca kabul ettiğin arkadaşlara görünür.",
            color = NabizColors.MutedMore,
            fontFamily = NabizBody,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(20.dp))

        TextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Kullanıcı adı") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = socialFieldColors(),
        )
        Spacer(Modifier.height(10.dp))
        TextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Görünen ad") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = socialFieldColors(),
        )
        if (fieldError != null) {
            Spacer(Modifier.height(6.dp))
            Text(fieldError, color = NabizColors.Error, fontFamily = NabizBody, fontSize = 12.sp)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (claiming) "..." else "Sosyali Aç",
            color = NabizColors.Background,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
                .background(if (username.length >= 3 && displayName.isNotBlank()) NabizColors.Accent else NabizColors.IconInactive)
                .clickable(enabled = !claiming && username.length >= 3 && displayName.isNotBlank()) {
                    onClaim(username, displayName)
                }
                .padding(vertical = 14.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun socialFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = NabizColors.Card,
    unfocusedContainerColor = NabizColors.Card,
    focusedTextColor = NabizColors.OnDark,
    unfocusedTextColor = NabizColors.OnDark,
    focusedLabelColor = NabizColors.Muted,
    unfocusedLabelColor = NabizColors.Muted,
    cursorColor = NabizColors.Accent,
    focusedIndicatorColor = NabizColors.Accent,
    unfocusedIndicatorColor = NabizColors.IconInactive,
)

private enum class SocialSection { FRIENDS, FEED, LEADERBOARD, CHALLENGES, NOTIFICATIONS }

@Composable
private fun SocialContent(
    viewModel: SocialViewModel,
    onOpenChatList: () -> Unit,
    onOpenChat: (conversationId: String, peerUserId: String, peerDisplayName: String) -> Unit,
    onOpenLiveWorkout: (sessionId: String, peerUserId: String, exerciseId: String) -> Unit,
    onNotificationsOpened: () -> Unit = {},
    onGoToWorkouts: () -> Unit = {},
) {
    // Sosyale girince kullanıcı ARKADAŞ LİSTESİ değil AKIŞ görsün — arkadaşlar
    // durağan, feed her açılışta yeni bir şey barındırma ihtimali en yüksek
    // bölüm. (Kullanıcı talebi: "sosyale basıldıgında otomatik olarak zaten
    // feede atsın beni.")
    var section by remember { mutableStateOf(SocialSection.FEED) }

    LaunchedEffect(section) {
        when (section) {
            SocialSection.FEED -> if (viewModel.feed.isEmpty()) viewModel.loadFeed(reset = true)
            SocialSection.LEADERBOARD -> if (viewModel.leaderboard.isEmpty()) viewModel.loadLeaderboard()
            SocialSection.NOTIFICATIONS -> {
                if (viewModel.notifications.isEmpty()) viewModel.loadNotifications()
                viewModel.markAllNotificationsRead()
                onNotificationsOpened()
            }
            SocialSection.CHALLENGES -> if (viewModel.challenges.isEmpty()) viewModel.loadChallenges()
            SocialSection.FRIENDS -> Unit
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = NabizDimens.ScreenPadding, vertical = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                ScreenHeader(title = "Sosyal", subtitle = "Arkadaşların, akışın, haftalık yarış.")
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NabizColors.Card)
                        .clickable(onClick = onOpenChatList),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "💬", fontSize = 18.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            SocialSectionSelector(
                selected = section,
                onSelect = { section = it },
                unreadNotifications = viewModel.notifications.any { !it.read },
                pendingFriendRequests = viewModel.incomingRequests.isNotEmpty(),
            )
        }

        // ★ GERÇEK BUG, DÜZELTİLDİ (ADR 0017) ★ `viewModel.error` üretiliyordu
        // (ör. arkadaşlık isteği reddi) ama HİÇ gösterilmiyordu — bu blok
        // eksikti. Kullanıcı bir eylemin başarısız olduğunu asla göremiyordu.
        viewModel.error?.let { message ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NabizDimens.ScreenPadding)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(NabizDimens.CardRadius))
                    .background(NabizColors.Error.copy(alpha = 0.14f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(message, color = NabizColors.Error, fontFamily = NabizBody, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(
                    "✕",
                    color = NabizColors.Error,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(onClick = viewModel::dismissError).padding(start = 8.dp),
                )
            }
        }

        when (section) {
            SocialSection.FRIENDS -> FriendsSection(viewModel, onOpenChat, onOpenLiveWorkout, Modifier.weight(1f))
            SocialSection.FEED -> FeedScreen(viewModel, Modifier.weight(1f), onGoToWorkouts = onGoToWorkouts)
            SocialSection.LEADERBOARD -> LeaderboardScreen(viewModel, Modifier.weight(1f))
            SocialSection.NOTIFICATIONS -> NotificationsSection(viewModel, Modifier.weight(1f))
            SocialSection.CHALLENGES -> ChallengesSection(viewModel, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ChallengesSection(viewModel: SocialViewModel, modifier: Modifier = Modifier) {
    var createDialogOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            viewModel.challengesLoading && viewModel.challenges.isEmpty() -> CircularProgressIndicator(
                color = NabizColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.challengesError != null && viewModel.challenges.isEmpty() -> Text(
                text = viewModel.challengesError.orEmpty(),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
                            .background(NabizColors.Accent)
                            .clickable { createDialogOpen = true }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "+ Yeni meydan okuma",
                            color = NabizColors.Background,
                            fontFamily = NabizBody,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }

                if (viewModel.challenges.isEmpty()) {
                    item {
                        Text(
                            text = "Henüz meydan okuma yok. Yukarıdan bir tane oluştur, arkadaşların katılsın.",
                            color = NabizColors.MutedMore,
                            fontFamily = NabizBody,
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    items(viewModel.challenges, key = { it.id }) { challenge ->
                        ChallengeCard(challenge)
                    }
                }
            }
        }

        if (createDialogOpen) {
            CreateChallengeDialog(
                creating = viewModel.creatingChallenge,
                onConfirm = { title, target, days ->
                    viewModel.createChallenge(title, null, target, days)
                },
                onDismiss = { createDialogOpen = false },
            )
        }
    }

    LaunchedEffect(viewModel.creatingChallenge) {
        if (!viewModel.creatingChallenge) createDialogOpen = false
    }
}

@Composable
private fun ChallengeCard(challenge: com.bitirmeprojesi.trainerasistantmobile.data.repository.Challenge) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(NabizColors.Card)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NabizColors.Accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🎯", fontSize = 15.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(challenge.title, color = NabizColors.OnDark, fontFamily = NabizBody, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Hedef: ${challenge.targetReps} tekrar",
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(10.dp))
        challenge.participants.forEach { p ->
            val ratio = (p.progressReps.toFloat() / challenge.targetReps).coerceIn(0f, 1f)
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = "${p.displayName ?: "Silinmiş kullanıcı"}${if (p.isMe) " (sen)" else ""} — ${p.progressReps}/${challenge.targetReps}",
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(NabizColors.IconInactive),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(NabizColors.Accent),
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateChallengeDialog(
    creating: Boolean,
    onConfirm: (title: String, targetReps: Int, durationDays: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("1000") }
    var days by remember { mutableStateOf("30") }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(NabizColors.Card)
                .padding(22.dp),
        ) {
            Text("Yeni meydan okuma", color = NabizColors.OnDark, fontFamily = NabizBody, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(16.dp))
            TextField(
                value = title, onValueChange = { title = it },
                label = { Text("Başlık (ör. 30 günde 1000 şınav)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), colors = socialFieldColors(),
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = target, onValueChange = { target = it.filter(Char::isDigit) },
                label = { Text("Hedef tekrar") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), colors = socialFieldColors(),
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = days, onValueChange = { days = it.filter(Char::isDigit) },
                label = { Text("Kaç gün") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), colors = socialFieldColors(),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (creating) "…" else "Oluştur",
                color = NabizColors.Background,
                fontFamily = NabizBody, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
                    .background(if (title.isNotBlank() && target.isNotBlank() && days.isNotBlank()) NabizColors.Accent else NabizColors.IconInactive)
                    .clickable(enabled = !creating && title.isNotBlank() && target.toIntOrNull() != null && days.toIntOrNull() != null) {
                        onConfirm(title, target.toInt(), days.toInt())
                    }
                    .padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun NotificationsSection(viewModel: SocialViewModel, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            viewModel.notificationsLoading && viewModel.notifications.isEmpty() -> CircularProgressIndicator(
                color = NabizColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.notificationsError != null && viewModel.notifications.isEmpty() -> Text(
                text = viewModel.notificationsError.orEmpty(),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
            )

            viewModel.notifications.isEmpty() -> Text(
                text = "Henüz bildirim yok.",
                color = NabizColors.MutedMore,
                fontFamily = NabizBody,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(viewModel.notifications, key = { it.id }) { item ->
                    NotificationRow(item)
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(item: com.bitirmeprojesi.trainerasistantmobile.data.repository.NotificationItem) {
    val actorName = item.actorDisplayName ?: "Silinmiş kullanıcı"
    val text = when (item.type) {
        "FRIEND_REQUEST" -> "$actorName sana arkadaşlık isteği gönderdi"
        "FRIEND_ACCEPTED" -> "$actorName arkadaşlık isteğini kabul etti"
        "POST_LIKED" -> "$actorName gönderini beğendi"
        "POST_COMMENTED" -> "$actorName gönderine yorum yaptı"
        else -> "$actorName ile ilgili yeni bir bildirim"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(if (item.read) NabizColors.Card else NabizColors.Accent.copy(alpha = 0.12f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialsAvatar(displayName = actorName, avatarSeed = item.actorAvatarSeed ?: item.actorUserId)
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            color = NabizColors.OnDark,
            fontFamily = NabizBody,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

private data class SocialTab(val section: SocialSection, val icon: String, val label: String)

private val SOCIAL_TABS = listOf(
    SocialTab(SocialSection.FEED, "📰", "Akış"),
    SocialTab(SocialSection.FRIENDS, "👥", "Arkadaş"),
    SocialTab(SocialSection.LEADERBOARD, "🏆", "Skor"),
    SocialTab(SocialSection.CHALLENGES, "🎯", "Yarış"),
    SocialTab(SocialSection.NOTIFICATIONS, "🔔", "Bildirim"),
)

/**
 * İkon + kısa etiket sekme şeridi (Figma "07 · Nabız" alt-nav idiyomu — dolu
 * ikon dairesi + küçük etiket). Eski hali 5 tam kelimeyi ("Meydan Okuma" dahil)
 * tek satırda eşit ağırlıkla sıkıştırıyordu; bu okunaksızlığın asıl kaynağıydı.
 */
@Composable
private fun SocialSectionSelector(
    selected: SocialSection,
    onSelect: (SocialSection) -> Unit,
    unreadNotifications: Boolean,
    pendingFriendRequests: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SOCIAL_TABS.forEach { tab ->
            val active = tab.section == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) NabizColors.Accent.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onSelect(tab.section) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) NabizColors.Accent else NabizColors.Card),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = tab.icon, fontSize = 16.sp)
                    }
                    val showDot = (tab.section == SocialSection.NOTIFICATIONS && unreadNotifications) ||
                        (tab.section == SocialSection.FRIENDS && pendingFriendRequests)
                    if (showDot) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(NabizColors.Cyan),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tab.label,
                    color = if (active) NabizColors.OnDark else NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun FriendsSection(
    viewModel: SocialViewModel,
    onOpenChat: (conversationId: String, peerUserId: String, peerDisplayName: String) -> Unit,
    onOpenLiveWorkout: (sessionId: String, peerUserId: String, exerciseId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 4.dp),
    ) {
        // ★ GERÇEK BUG, DÜZELTİLDİ (2026-08-26) ★ "Bekleyen istekler" önceden
        // arama kutusunun VE arama sonuçlarının ALTINDAYDI — kullanıcı gelen
        // arkadaşlık isteğini "hiçbir sayfada göremiyorum" diye bildirdi.
        // Artık bölümün EN ÜSTÜNDE: kullanıcı Arkadaş sekmesine girdiği anda
        // ilk gördüğü şey bekleyen isteği oluyor, aramayla hiç etkileşmeden.
        if (viewModel.incomingRequests.isNotEmpty()) {
            item {
                SectionTitle("Bekleyen istekler (${viewModel.incomingRequests.size})")
                Spacer(Modifier.height(8.dp))
            }
            items(viewModel.incomingRequests) { request ->
                IncomingRequestRow(
                    request,
                    onAccept = { viewModel.acceptRequest(request.userId) },
                    onReject = { viewModel.rejectRequest(request.userId) },
                )
                Spacer(Modifier.height(8.dp))
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        item {
            TextField(
                value = viewModel.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                label = { Text("@kullanıcı adı ara") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = socialFieldColors(),
            )
        }

        if (viewModel.searchResults.isNotEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                SectionTitle("Arama sonuçları")
                Spacer(Modifier.height(8.dp))
            }
            items(viewModel.searchResults) { result ->
                SearchResultRow(
                    result,
                    sending = result.userId in viewModel.sendingRequestTo,
                    onAdd = { viewModel.sendFriendRequest(result.userId) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            SectionTitle("Arkadaşların (${viewModel.friends.size})")
            Spacer(Modifier.height(8.dp))
        }

        if (viewModel.friends.isEmpty()) {
            item {
                Text(
                    text = "Henüz arkadaşın yok. Yukarıdan kullanıcı adıyla ara.",
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
            }
        } else {
            items(viewModel.friends) { friend ->
                FriendRow(
                    friend = friend,
                    onMessage = {
                        viewModel.startChat(friend.userId) { conversationId ->
                            onOpenChat(conversationId, friend.userId, friend.displayName)
                        }
                    },
                    onCoWorkout = {
                        // v1 kapsamı bilinçli dar: egzersiz seçici YOK, doğrudan
                        // şınav ile davet gönderilir (deadlift/bench press'in
                        // "TOO_FAST only" kapsam daraltmasıyla aynı disiplin —
                        // co-workout'un kanıtlanması gereken asıl şey canlı
                        // sayaç senkronizasyonu, egzersiz seçimi değil).
                        viewModel.startLiveWorkout(friend.userId, WorkoutRecord.PUSH_UP) { sessionId ->
                            onOpenLiveWorkout(sessionId, friend.userId, WorkoutRecord.PUSH_UP)
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Figma'nın "Ex play" dairesel vurgu düğmesi idiyomunun metin-eylem hali. */
@Composable
private fun PillButton(text: String, filled: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Text(
        text = text,
        color = if (filled) NabizColors.Background else NabizColors.Accent,
        fontFamily = NabizBody,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (filled) NabizColors.Accent else NabizColors.Accent.copy(alpha = 0.14f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/**
 * ★ GERÇEK BUG, DÜZELTİLDİ (ADR 0017) ★ Önceden HER arama sonucu "Ekle"
 * gösteriyordu — zaten arkadaş, zaten PENDING ya da (kendi kullanıcı adını
 * arayınca) kendisi için bile. Tıklama sunucuda sessizce reddediliyor ya da
 * hiçbir şey değiştirmiyordu, kullanıcı "arkadaşlık isteği gönderemiyorum"
 * diye bildirdi. `relationship_status` artık gerçek durumu taşıyor.
 */
@Composable
private fun SearchResultRow(profile: SocialProfileSummary, sending: Boolean, onAdd: () -> Unit) {
    ProfileRow(displayName = profile.displayName, username = profile.username, avatarSeed = profile.avatarSeed) {
        when (profile.relationshipStatus) {
            "FRIENDS" -> Text("Arkadaşsın", color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 12.sp)
            "PENDING_OUTGOING" -> Text("İstek gönderildi", color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 12.sp)
            "PENDING_INCOMING" -> PillButton(text = "İsteği kabul et", filled = true, enabled = !sending, onClick = onAdd)
            else -> PillButton(text = if (sending) "…" else "Ekle", filled = true, enabled = !sending, onClick = onAdd)
        }
    }
}

@Composable
private fun IncomingRequestRow(request: PendingRequest, onAccept: () -> Unit, onReject: () -> Unit) {
    ProfileRow(displayName = request.displayName, username = request.username, avatarSeed = request.avatarSeed) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(text = "Reddet", filled = false, onClick = onReject)
            PillButton(text = "Kabul et", filled = true, onClick = onAccept)
        }
    }
}

@Composable
private fun FriendRow(friend: Friend, onMessage: () -> Unit, onCoWorkout: () -> Unit) {
    ProfileRow(displayName = friend.displayName, username = friend.username, avatarSeed = friend.avatarSeed) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(text = "🏋 Antrenman", filled = false, onClick = onCoWorkout)
            PillButton(text = "💬 Mesaj", filled = true, onClick = onMessage)
        }
    }
}

@Composable
private fun ProfileRow(
    displayName: String,
    username: String,
    avatarSeed: String,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(NabizColors.Card)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(displayName = displayName, avatarSeed = avatarSeed)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = displayName,
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
                Text(
                    text = "@$username",
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 12.sp,
                )
            }
        }
        trailing?.invoke()
    }
}
