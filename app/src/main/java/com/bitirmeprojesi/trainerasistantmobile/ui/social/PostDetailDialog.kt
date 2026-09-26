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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Comment
import com.bitirmeprojesi.trainerasistantmobile.ui.components.InitialsAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens

/**
 * Gönderi detayı — Twitter/X'teki "tweet'e bas, tüm yanıtları gör" ekranı
 * (Faz S13). Önceden yorumlar `PostCard` içinde aç/kapa küçük bir bölümdü;
 * sahip "Twitter'daki gibi tüm yorumları görebileyim, yoruma yorum da olsun"
 * istedi. Tam ekran diyalog (mevcut `MotivationComposerScreen`/
 * `RepReplayDialog` desenindeki gibi — ayrı bir nav hedefi değil, ViewModel
 * durumuyla açılıp kapanıyor).
 *
 * ★ TEK SEVİYE YANIT ★ Backend yalnızca yorum -> yanıt derinliğine izin
 * veriyor (migration 008). Bir YANITA "Yanıtla" basmak da o yanıtın ait
 * olduğu ÜST yoruma yanıt yazar — [topLevel] parametresi bunu garanti eder.
 */
@Composable
fun PostDetailDialog(viewModel: SocialViewModel) {
    val post = viewModel.openPostDetail ?: return

    Dialog(
        onDismissRequest = viewModel::closePostDetail,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NabizColors.Background)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = NabizDimens.ScreenPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "✕",
                    color = NabizColors.OnDark,
                    fontSize = 18.sp,
                    modifier = Modifier.clickable(onClick = viewModel::closePostDetail).padding(end = 12.dp),
                )
                Text(
                    text = "Gönderi",
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when {
                    viewModel.detailCommentsLoading && viewModel.detailComments.isEmpty() -> CircularProgressIndicator(
                        color = NabizColors.Accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.align(Alignment.Center).size(28.dp),
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 8.dp),
                    ) {
                        item {
                            PostSummaryHeader(post)
                            Spacer(Modifier.height(16.dp))
                        }

                        if (viewModel.detailComments.isEmpty() && !viewModel.detailCommentsLoading) {
                            item {
                                Text(
                                    text = "Henüz yorum yok. İlk yorumu sen yaz.",
                                    color = NabizColors.MutedMore,
                                    fontFamily = NabizBody,
                                    fontSize = 13.sp,
                                )
                            }
                        }

                        items(viewModel.detailComments, key = { it.id }) { comment ->
                            CommentThread(comment = comment, viewModel = viewModel)
                            Spacer(Modifier.height(4.dp))
                        }

                        if (viewModel.detailNextCursor != null) {
                            item {
                                Text(
                                    text = if (viewModel.detailCommentsLoading) "Yükleniyor…" else "Daha fazla yorum",
                                    color = NabizColors.Muted,
                                    fontFamily = NabizBody,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !viewModel.detailCommentsLoading) {
                                            viewModel.loadDetailComments(reset = false)
                                        }
                                        .padding(vertical = 14.dp),
                                )
                            }
                        }
                    }
                }
            }

            CommentComposer(
                replyingTo = viewModel.replyingTo,
                posting = viewModel.postingDetailComment,
                error = viewModel.detailCommentsError,
                onCancelReply = viewModel::cancelReply,
                onSubmit = viewModel::submitDetailComment,
            )
        }
    }
}

@Composable
private fun PostSummaryHeader(post: com.bitirmeprojesi.trainerasistantmobile.data.repository.Post) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(NabizColors.Card)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(displayName = post.authorDisplayName, avatarSeed = post.authorAvatarSeed)
            Spacer(Modifier.width(10.dp))
            Text(post.authorDisplayName, color = NabizColors.OnDark, fontFamily = NabizBody, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        if (post.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(post.note, color = NabizColors.OnDark, fontFamily = NabizBody, fontSize = 13.sp)
        }
    }
}

/** Bir üst yorum + (açıksa) altındaki yanıtlar. */
@Composable
private fun CommentThread(comment: Comment, viewModel: SocialViewModel) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CommentRow(comment = comment, topLevel = comment, viewModel = viewModel)

        if (comment.replyCount > 0) {
            val replies = viewModel.repliesFor(comment.id)
            Text(
                text = when {
                    viewModel.isLoadingReplies(comment.id) -> "…"
                    replies != null -> "Yanıtları gizle"
                    else -> "${comment.replyCount} yanıtı göster"
                },
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(start = 44.dp, top = 4.dp)
                    .clickable(enabled = !viewModel.isLoadingReplies(comment.id)) { viewModel.toggleReplies(comment.id) },
            )
            replies?.forEach { reply ->
                Spacer(Modifier.height(6.dp))
                CommentRow(comment = reply, topLevel = comment, viewModel = viewModel, indented = true)
            }
        }
    }
}

@Composable
private fun CommentRow(comment: Comment, topLevel: Comment, viewModel: SocialViewModel, indented: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 34.dp else 0.dp, top = 10.dp),
    ) {
        InitialsAvatar(displayName = comment.authorDisplayName, avatarSeed = comment.authorAvatarSeed, size = 28.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(comment.authorDisplayName, color = NabizColors.OnDark, fontFamily = NabizBody, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
                Text(formatRelative(comment.createdAtEpochMs), color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 10.sp)
            }
            Text(comment.body, color = NabizColors.OnDark, fontFamily = NabizBody, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            Text(
                text = "Yanıtla",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { viewModel.startReplyTo(topLevel) },
            )
        }
    }
}

@Composable
private fun CommentComposer(
    replyingTo: Comment?,
    posting: Boolean,
    error: String?,
    onCancelReply: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NabizColors.Card)
            .padding(horizontal = NabizDimens.ScreenPadding, vertical = 10.dp),
    ) {
        if (replyingTo != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = "${replyingTo.authorDisplayName}'e yanıt yazıyorsun",
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "✕",
                    color = NabizColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable(onClick = onCancelReply),
                )
            }
        }
        if (error != null) {
            Text(error, color = NabizColors.Error, fontFamily = NabizBody, fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(if (replyingTo != null) "Yanıt yaz…" else "Yorum yaz…", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = NabizColors.Background,
                    unfocusedContainerColor = NabizColors.Background,
                    focusedTextColor = NabizColors.OnDark,
                    unfocusedTextColor = NabizColors.OnDark,
                    cursorColor = NabizColors.Accent,
                    focusedIndicatorColor = NabizColors.Accent,
                    unfocusedIndicatorColor = NabizColors.IconInactive,
                ),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (posting) "…" else "Gönder",
                color = if (draft.isBlank() || posting) NabizColors.IconInactive else NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier.clickable(enabled = draft.isNotBlank() && !posting) {
                    onSubmit(draft)
                    draft = ""
                },
            )
        }
    }
}
