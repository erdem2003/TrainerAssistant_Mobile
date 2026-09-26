package com.bitirmeprojesi.trainerasistantmobile.ui.chat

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Conversation
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.InitialsAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Konuşma listesi (ADR 0014, Faz S6).
 *
 * Sosyal sekmesinden farklı bir ekran — arkadaş listesi/feed/skor tablosunun
 * bulunduğu sekmeden bilinçli AYRI, çünkü sohbet kendi gezinme derinliğine
 * sahip (liste → tek sohbet), diğer üçü tek ekranda kalıyor.
 */
@Composable
fun ConversationListScreen(
    onOpenConversation: (conversationId: String, peerUserId: String, peerDisplayName: String, peerAvatarSeed: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConversationListViewModel = hiltViewModel(),
) {
    Column(modifier = modifier.fillMaxSize().background(NabizColors.Background)) {
        Column(modifier = Modifier.padding(horizontal = NabizDimens.ScreenPadding, vertical = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onClick = onBack)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Sohbetler",
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 26.sp,
            )
        }

        when {
            viewModel.loading && viewModel.conversations.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = NabizColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(32.dp))
            }

            viewModel.error != null && viewModel.conversations.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = NabizDimens.ScreenPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(viewModel.error.orEmpty(), color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 13.sp)
            }

            viewModel.conversations.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = NabizDimens.ScreenPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Henüz sohbetin yok. Sosyal sekmesinden bir arkadaşına mesaj göndererek başlayabilirsin.",
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(viewModel.conversations, key = { it.id }) { conversation ->
                    ConversationRow(
                        conversation = conversation,
                        onClick = {
                            onOpenConversation(
                                conversation.id,
                                conversation.peerUserId,
                                conversation.peerDisplayName,
                                conversation.peerAvatarSeed,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: Conversation, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.Card)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialsAvatar(displayName = conversation.peerDisplayName, avatarSeed = conversation.peerAvatarSeed)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = conversation.peerDisplayName,
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = previewText(conversation),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
        if (conversation.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NabizColors.Accent)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = conversation.unreadCount.toString(),
                    color = NabizColors.Background,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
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
