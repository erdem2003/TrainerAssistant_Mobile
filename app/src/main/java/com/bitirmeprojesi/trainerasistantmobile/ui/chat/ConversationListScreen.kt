package com.bitirmeprojesi.trainerasistantmobile.ui.chat

import com.bitirmeprojesi.trainerasistantmobile.ads.nativeAdItem
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Conversation
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSystemBars
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Konuşma listesi (ADR 0014, Faz S6) — Figma `Mesajlar / Liste` (48:2) ve boş (48:58).
 * Sohbet kendi gezinme derinliğine sahip (liste → tek sohbet), Sosyal sekmesinden ayrı.
 */
@Composable
fun ConversationListScreen(
    onOpenConversation: (conversationId: String, peerUserId: String, peerDisplayName: String, peerAvatarSeed: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConversationListViewModel = hiltViewModel(),
) {
    ConversationListContent(
        viewModel.conversations, viewModel.loading, viewModel.error,
        onOpen = { onOpenConversation(it.id, it.peerUserId, it.peerDisplayName, it.peerAvatarSeed) },
        onBack = onBack, onRetry = viewModel::refresh, modifier = modifier,
    )
}

@Composable
internal fun ConversationListContent(
    conversations: List<Conversation>,
    loading: Boolean,
    error: String?,
    onOpen: (Conversation) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    HacimSystemBars(lightBars = true)
    Column(modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Mesajlar", onBack)
        when {
            conversations.isEmpty() && loading -> Column(
                Modifier.padding(horizontal = HacimSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            ) { repeat(4) { HacimSkeleton(Modifier.fillMaxWidth().height(68.dp), HacimRadius.xl) } }
            conversations.isEmpty() && error != null -> HacimEmptyState(
                R.drawable.ill3d_cloud_off, "Mesajlar alınamadı.", "Bağlantını kontrol edip tekrar dene.",
                Modifier.padding(top = 120.dp), actionLabel = "Tekrar dene", onAction = onRetry,
            )
            // "Arkadaş bul" Sosyal'e döner — arkadaş listesi ve arama orada.
            conversations.isEmpty() -> HacimEmptyState(
                R.drawable.ill3d_bubble, "Henüz mesaj yok.", "Bir arkadaşının profilinden sohbet başlat.",
                Modifier.padding(top = 200.dp), actionLabel = "Arkadaş bul", onAction = onBack,
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            ) {
                items(conversations.take(3), key = { it.id }) { ConversationRow(it, today) { onOpen(it) } }
                // Yerel reklam: ilk üç konuşmadan sonra tek kart.
                nativeAdItem("conversations")
                items(conversations.drop(3), key = { it.id }) { ConversationRow(it, today) { onOpen(it) } }
            }
        }
    }
}

/** Figma `ConversationRow`. */
@Composable
private fun ConversationRow(conversation: Conversation, today: LocalDate, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HacimRadius.xl))
            .background(c.bgSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HacimAvatar(initialsOf(conversation.peerDisplayName))
        Column(Modifier.weight(1f)) {
            Text(conversation.peerDisplayName, style = HacimType.bodyMStrong, color = c.textPrimary, maxLines = 2)
            Text(
                previewText(conversation),
                style = HacimType.caption,
                color = if (conversation.unreadCount > 0) c.textPrimary else c.textSecondary,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
            conversation.lastMessageAtEpochMs?.let { Text(timeLabel(it, today), style = HacimType.caption, color = c.textSecondary) }
            if (conversation.unreadCount > 0) {
                Text(
                    "${conversation.unreadCount}", style = HacimType.label, color = c.textOnBrand,
                    modifier = Modifier.clip(CircleShape).background(c.bgBrand).padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
    }
}

private fun previewText(conversation: Conversation): String = when {
    conversation.lastMessageRedacted -> "Bu mesaj silindi"
    conversation.lastMessage == null -> "Henüz mesaj yok"
    conversation.lastMessageFromMe -> "Sen: ${conversation.lastMessage}"
    else -> conversation.lastMessage
}

/** Bugün "14:20", dün "Dün", bu hafta "Pzt", daha önce "12 Eyl". */
private fun timeLabel(epochMs: Long, today: LocalDate): String {
    val at = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault())
    val days = ChronoUnit.DAYS.between(at.toLocalDate(), today)
    val tr = Locale("tr")
    return when {
        days <= 0 -> at.format(DateTimeFormatter.ofPattern("HH:mm", tr))
        days == 1L -> "Dün"
        days < 7 -> at.format(DateTimeFormatter.ofPattern("EEE", tr)).replaceFirstChar { it.titlecase(tr) }
        else -> at.format(DateTimeFormatter.ofPattern("d MMM", tr))
    }
}
