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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatMessage
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Tek bir sohbet (ADR 0014, Faz S6).
 *
 * `peerUserId` mesajın "benden mi karşı taraftan mı" olduğunu ayırt etmek
 * için kullanılıyor — ayrı bir "kendi user_id'm" sorgusuna gerek yok, tek
 * karşılaştırma yeterli (`message.senderId == peerUserId` ise karşı taraf).
 */
@Composable
fun ChatScreen(
    conversationId: String,
    peerUserId: String,
    peerDisplayName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    LaunchedEffect(conversationId) { viewModel.open(conversationId) }

    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Ekran açıkken en alta gelindiğinde okundu işaretlenir — mesaj listesi
    // her değiştiğinde değil, yalnızca kullanıcı gerçekten son mesajı
    // GÖRDÜĞÜNDE (liste zaten en alttaysa).
    LaunchedEffect(viewModel.messages.size) {
        if (viewModel.messages.isNotEmpty()) {
            listState.scrollToItem(viewModel.messages.size - 1)
            viewModel.markRead()
        }
    }

    Column(modifier = modifier.fillMaxSize().background(NabizColors.Background)) {
        Row(
            modifier = Modifier.padding(horizontal = NabizDimens.ScreenPadding, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onClick = onBack)
            Spacer(Modifier.width(12.dp))
            Text(
                text = peerDisplayName,
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                viewModel.loading && viewModel.messages.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = NabizColors.Accent, strokeWidth = 2.dp)
                }

                viewModel.error != null && viewModel.messages.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = NabizDimens.ScreenPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(viewModel.error.orEmpty(), color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 13.sp)
                }

                viewModel.messages.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = NabizDimens.ScreenPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Henüz mesaj yok. İlk mesajı sen gönder.",
                        color = NabizColors.MutedMore,
                        fontFamily = NabizBody,
                        fontSize = 13.sp,
                    )
                }

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(viewModel.messages, key = { it.id }) { message ->
                        MessageBubble(
                            message = message,
                            fromMe = message.senderId != peerUserId,
                            readByPeer = message.senderId != peerUserId && message.seq <= viewModel.peerReadUpToSeq,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = NabizDimens.ScreenPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Mesaj yaz…") },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = NabizColors.Card,
                    unfocusedContainerColor = NabizColors.Card,
                    focusedTextColor = NabizColors.OnDark,
                    unfocusedTextColor = NabizColors.OnDark,
                    cursorColor = NabizColors.Accent,
                    focusedIndicatorColor = NabizColors.Accent,
                    unfocusedIndicatorColor = NabizColors.IconInactive,
                ),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (viewModel.sending) "…" else "Gönder",
                color = if (draft.isBlank() || viewModel.sending) NabizColors.IconInactive else NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
                    .clickable(enabled = draft.isNotBlank() && !viewModel.sending) {
                        viewModel.send(draft)
                        draft = ""
                    }
                    .padding(12.dp),
            )
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, fromMe: Boolean, readByPeer: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromMe) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(NabizDimens.CardRadius))
                .background(if (fromMe) NabizColors.Accent else NabizColors.Card)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = if (message.redacted) "Bu mesaj silindi" else message.body.orEmpty(),
                color = if (fromMe) NabizColors.Background else NabizColors.OnDark,
                fontFamily = NabizBody,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatTime(message.createdAtEpochMs) + if (fromMe && readByPeer) " · okundu" else "",
                color = if (fromMe) NabizColors.Background.copy(alpha = 0.7f) else NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 10.sp,
            )
        }
    }
}

private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale("tr"))

private fun formatTime(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(TIME_FORMATTER)
