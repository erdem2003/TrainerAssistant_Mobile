package com.bitirmeprojesi.trainerasistantmobile.ui.chat

import androidx.compose.runtime.DisposableEffect
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatMessage
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSystemBars
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Tek bir sohbet (ADR 0014, Faz S6) — Figma `Mesajlar / Sohbet` (48:102),
 * gönderilemedi (48:146), arkadaşlık bitti (48:188).
 *
 * `peerUserId` mesajın kimden olduğunu ayırt ediyor (`senderId == peerUserId`
 * karşı taraf). Figma'daki "çevrimiçi · bugün çalıştı" durumu sunucuda yok.
 */
@Composable
fun ChatScreen(
    conversationId: String,
    peerUserId: String,
    peerDisplayName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLiveWorkout: (sessionId: String, peerUserId: String, exerciseId: String) -> Unit = { _, _, _ -> },
    viewModel: ChatViewModel = hiltViewModel(),
) {
    LaunchedEffect(conversationId) { viewModel.open(conversationId) }
    // Açık sohbetin mesajı için ön planda push bildirimi gösterilmez.
    DisposableEffect(conversationId) {
        PushNavigation.activeConversationId = conversationId
        onDispose {
            if (PushNavigation.activeConversationId == conversationId) PushNavigation.activeConversationId = null
        }
    }
    ChatContent(
        peerName = peerDisplayName,
        messages = viewModel.messages,
        failed = viewModel.failed,
        isMine = { it.senderId != peerUserId },
        peerReadUpToSeq = viewModel.peerReadUpToSeq,
        loading = viewModel.loading,
        error = viewModel.error,
        ended = viewModel.friendshipEnded,
        sending = viewModel.sending,
        onBack = onBack,
        onSend = viewModel::send,
        onRetry = viewModel::retry,
        onCoWorkout = {
            // v1: davet şınavla gider — Sosyal > Arkadaşlar'daki aynı karar.
            viewModel.inviteLive(peerUserId, WorkoutRecord.PUSH_UP) { onOpenLiveWorkout(it, peerUserId, WorkoutRecord.PUSH_UP) }
        },
        onSeenLatest = viewModel::markRead,
        modifier = modifier,
    )
}

@Composable
internal fun ChatContent(
    peerName: String,
    messages: List<ChatMessage>,
    failed: List<FailedMessage>,
    isMine: (ChatMessage) -> Boolean,
    peerReadUpToSeq: Int,
    loading: Boolean,
    error: String?,
    ended: Boolean,
    sending: Boolean,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onRetry: (FailedMessage) -> Unit,
    onCoWorkout: () -> Unit,
    onSeenLatest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    HacimSystemBars(lightBars = true)
    val listState = rememberLazyListState()
    val total = messages.size + failed.size
    // Son mesaja inilince okundu işaretlenir — yalnızca kullanıcı gerçekten gördüğünde.
    LaunchedEffect(total) {
        if (total > 0) {
            listState.scrollToItem(total - 1)
            onSeenLatest()
        }
    }
    val lastReadMine = messages.lastOrNull { isMine(it) && it.seq <= peerReadUpToSeq }?.id

    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HacimIconButton(HacimIcons.ChevronLeft, "Geri", onBack, size = 48.dp)
            HacimAvatar(initialsOf(peerName))
            Column(Modifier.weight(1f)) {
                Text(peerName, style = HacimType.bodyMStrong, color = c.textPrimary, maxLines = 1)
                if (ended) Text("Artık arkadaş değilsiniz", style = HacimType.caption, color = c.textSecondary)
            }
            if (!ended) HacimIconButton(HacimIcons.Flame, "Birlikte antrenman", onCoWorkout, size = 48.dp)
        }

        Box(Modifier.weight(1f)) {
            when {
                messages.isEmpty() && failed.isEmpty() && loading -> Column(
                    Modifier.fillMaxSize().padding(HacimSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
                ) {
                    HacimSkeleton(Modifier.fillMaxWidth(0.7f).height(56.dp), HacimRadius.xl)
                    HacimSkeleton(Modifier.fillMaxWidth(0.6f).height(44.dp).align(Alignment.End), HacimRadius.xl)
                    HacimSkeleton(Modifier.fillMaxWidth(0.7f).height(56.dp), HacimRadius.xl)
                }
                messages.isEmpty() && failed.isEmpty() -> Text(
                    error ?: "Henüz mesaj yok. İlk mesajı sen gönder.",
                    style = HacimType.bodyM, color = c.textSecondary, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = HacimSpacing.x2xl),
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = HacimSpacing.screen, vertical = HacimSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
                ) {
                    var lastDay: LocalDate? = null
                    messages.forEach { m ->
                        val day = m.createdAtEpochMs.toLocalDate()
                        if (day != lastDay) {
                            lastDay = day
                            item(key = "day-$day") { DayLabel(day) }
                        }
                        item(key = m.id) {
                            val mine = isMine(m)
                            Bubble(
                                text = if (m.redacted) "Bu mesaj silindi" else m.body.orEmpty(),
                                mine = mine, redacted = m.redacted,
                                meta = m.createdAtEpochMs.clock() + if (m.id == lastReadMine) " · Okundu" else "",
                                metaBrand = m.id == lastReadMine,
                            )
                        }
                    }
                    items(failed, key = { "failed-${it.id}" }) { f ->
                        Bubble(f.body, mine = true, redacted = false, meta = "Gönderilemedi · tekrar dene", failed = true, onMetaClick = { onRetry(f) })
                    }
                }
            }
        }

        if (ended) {
            Text(
                "Arkadaşlık bittiği için yeni mesaj gönderilemez. Geçmiş okunabilir kalır.",
                style = HacimType.bodyM, color = c.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(c.bgSurface)
                    .navigationBarsPadding()
                    .padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.lg),
            )
        } else {
            Composer(sending, onSend)
        }
    }
}

@Composable
private fun DayLabel(day: LocalDate) {
    val today = LocalDate.now()
    val label = when (day) {
        today -> "Bugün"
        today.minusDays(1) -> "Dün"
        else -> day.format(DateTimeFormatter.ofPattern("d MMMM", Locale("tr")))
    }
    Text(
        label, style = HacimType.label, color = HacimTheme.colors.textSecondary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = HacimSpacing.sm),
    )
}

/** Figma `MessageBubble`: benden = kobalt sağda, karşıdan = beyaz solda. */
@Composable
private fun Bubble(
    text: String,
    mine: Boolean,
    redacted: Boolean,
    meta: String,
    metaBrand: Boolean = false,
    failed: Boolean = false,
    onMetaClick: (() -> Unit)? = null,
) {
    val c = HacimTheme.colors
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start, modifier = Modifier.widthIn(max = 272.dp)) {
            Text(
                text,
                style = if (redacted) HacimType.caption else HacimType.bodyM,
                color = when {
                    redacted -> c.textDisabled
                    mine -> c.textOnBrand
                    else -> c.textPrimary
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(HacimRadius.xl))
                    .background(
                        when {
                            redacted -> c.bgSurfaceMuted
                            failed -> c.bgBrand.copy(alpha = 0.85f)
                            mine -> c.bgBrand
                            else -> c.bgSurface
                        },
                    )
                    .padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
            )
            Text(
                meta,
                style = HacimType.caption,
                color = when {
                    failed -> c.textError
                    metaBrand -> c.textBrand
                    else -> c.textSecondary
                },
                modifier = Modifier
                    .padding(top = HacimSpacing.xs, bottom = HacimSpacing.xs)
                    .then(if (onMetaClick != null) Modifier.clickable(onClick = onMetaClick) else Modifier),
            )
        }
    }
}

@Composable
private fun Composer(sending: Boolean, onSend: (String) -> Unit) {
    val c = HacimTheme.colors
    var draft by remember { mutableStateOf("") }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(c.bgSurface)
            .navigationBarsPadding()
            .imePadding()
            .padding(start = HacimSpacing.screen, end = HacimSpacing.md, top = HacimSpacing.md, bottom = HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        BasicTextField(
            draft, { draft = it.take(2000) },
            textStyle = HacimType.bodyM.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.textBrand),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (draft.isEmpty()) Text("Mesaj yaz…", style = HacimType.bodyM, color = c.textDisabled)
                inner()
            },
        )
        HacimIconButton(
            HacimIcons.Send, "Gönder",
            { if (draft.isNotBlank() && !sending) { onSend(draft); draft = "" } },
            size = 48.dp, style = HacimIconButtonStyle.Brand,
        )
    }
}

internal fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

private fun Long.clock(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm", Locale("tr")))
