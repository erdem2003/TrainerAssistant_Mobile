package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Comment
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatarSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Gönderi detayı — Figma `Sosyal / Gönderi detayı` (45:537). Twitter'ın tweet
 * sayfası gibi: kart + tüm yorumlar + yoruma yanıt (TEK seviye; yanıtın yanıtı
 * sunucuda 404, bu yüzden yanıt her zaman üst yoruma bağlanıyor).
 */
@Composable
fun PostDetailDialog(viewModel: SocialViewModel, photo: @Composable (Post) -> Unit = {}) {
    val post = viewModel.openPostDetail ?: return
    HacimFullScreenDialog(viewModel::closePostDetail, lightBars = true) {
        PostDetailContent(
            post = post,
            comments = viewModel.detailComments,
            loading = viewModel.detailCommentsLoading,
            error = viewModel.detailCommentsError,
            hasMore = viewModel.detailNextCursor != null,
            repliesFor = viewModel::repliesFor,
            loadingReplies = viewModel::isLoadingReplies,
            replyingTo = viewModel.replyingTo,
            posting = viewModel.postingDetailComment,
            loadingClip = viewModel.loadingClip,
            onBack = viewModel::closePostDetail,
            onLike = { viewModel.toggleLike(post) },
            onPlayClip = { viewModel.playClip(post.id) },
            onLoadMore = { viewModel.loadDetailComments(reset = false) },
            onToggleReplies = viewModel::toggleReplies,
            onReply = viewModel::startReplyTo,
            onCancelReply = viewModel::cancelReply,
            onSubmit = viewModel::submitDetailComment,
            photo = { photo(post) },
        )
    }
}

@Composable
internal fun PostDetailContent(
    post: Post,
    comments: List<Comment>,
    loading: Boolean,
    error: String?,
    hasMore: Boolean,
    repliesFor: (String) -> List<Comment>?,
    loadingReplies: (String) -> Boolean,
    replyingTo: Comment?,
    posting: Boolean,
    loadingClip: Boolean,
    onBack: () -> Unit,
    onLike: () -> Unit,
    onPlayClip: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleReplies: (String) -> Unit,
    onReply: (Comment) -> Unit,
    onCancelReply: () -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    photo: @Composable () -> Unit = {},
) {
    val c = HacimTheme.colors
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Gönderi", onBack)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x2xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            item {
                PostCard(post, loadingClip, onLike = onLike, onOpen = {}, onPlayClip = onPlayClip, onOpenAuthor = {}, photo = photo)
            }
            item { Text("Yorumlar · ${post.commentCount}", style = HacimType.h2, color = c.textPrimary, modifier = Modifier.padding(top = HacimSpacing.sm)) }
            when {
                comments.isEmpty() && loading -> items(3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                        HacimSkeleton(Modifier.size(44.dp), HacimRadius.md)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                            HacimSkeleton(Modifier.fillMaxWidth(0.4f).height(12.dp))
                            HacimSkeleton(Modifier.fillMaxWidth(0.9f).height(12.dp))
                        }
                    }
                }
                comments.isEmpty() -> item {
                    Text("Henüz yorum yok. İlk yorumu sen yaz.", style = HacimType.bodyM, color = c.textSecondary)
                }
                else -> items(comments, key = { it.id }) { comment ->
                    Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                        CommentRow(comment, HacimAvatarSize.M) {
                            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
                                Text("Yanıtla", style = HacimType.label, color = c.textBrand, modifier = Modifier.clickable { onReply(comment) })
                                if (comment.replyCount > 0) {
                                    val open = repliesFor(comment.id) != null
                                    Text("·", style = HacimType.label, color = c.textBrand)
                                    Text(
                                        when {
                                            loadingReplies(comment.id) -> "Yükleniyor…"
                                            open -> "Yanıtları gizle"
                                            else -> "${comment.replyCount} yanıtı göster"
                                        },
                                        style = HacimType.label, color = c.textBrand,
                                        modifier = Modifier.clickable(enabled = !loadingReplies(comment.id)) { onToggleReplies(comment.id) },
                                    )
                                }
                            }
                        }
                        repliesFor(comment.id)?.forEach { reply ->
                            CommentRow(reply, HacimAvatarSize.S, Modifier.padding(start = 56.dp))
                        }
                    }
                }
            }
            if (hasMore) item {
                HacimButton(if (loading) "Yükleniyor…" else "Daha fazla yorum", onLoadMore, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, enabled = !loading)
            }
        }
        CommentComposer(replyingTo, posting, error, onCancelReply, onSubmit)
    }
}

@Composable
private fun CommentRow(comment: Comment, size: HacimAvatarSize, modifier: Modifier = Modifier, footer: @Composable () -> Unit = {}) {
    val c = HacimTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        HacimAvatar(initialsOf(comment.authorDisplayName), size = size)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Text(comment.authorDisplayName, style = HacimType.bodyMStrong, color = c.textPrimary)
                Text(timeAgo(comment.createdAtEpochMs), style = HacimType.caption, color = c.textSecondary)
            }
            Text(comment.body, style = HacimType.bodyM, color = c.textPrimary)
            footer()
        }
    }
}

/** Alt yorum çubuğu: yanıt hedefi (varsa) + alan + gönder. */
@Composable
private fun CommentComposer(replyingTo: Comment?, posting: Boolean, error: String?, onCancelReply: () -> Unit, onSubmit: (String) -> Unit) {
    val c = HacimTheme.colors
    var draft by remember { mutableStateOf("") }
    // "Yanıtla" alanı odaklayıp klavyeyi açar; aksi hâlde kullanıcı yanıt modunu
    // görüp ayrıca kutuya dokunmak zorunda kalıyordu.
    val focus = remember { FocusRequester() }
    LaunchedEffect(replyingTo?.id) { if (replyingTo != null) focus.requestFocus() }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(c.bgSurface)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.md),
    ) {
        if (error != null) Text(error, style = HacimType.caption, color = c.textError, modifier = Modifier.padding(bottom = HacimSpacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
            Column(Modifier.weight(1f)) {
                if (replyingTo != null) {
                    Text(
                        "${replyingTo.authorDisplayName}’ya yanıt · vazgeç",
                        style = HacimType.label, color = c.textBrand,
                        modifier = Modifier.clickable(onClick = onCancelReply),
                    )
                }
                BasicTextField(
                    draft, { draft = it },
                    textStyle = HacimType.bodyM.copy(color = c.textPrimary),
                    cursorBrush = SolidColor(c.textBrand),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).padding(vertical = HacimSpacing.xs),
                    decorationBox = { inner ->
                        if (draft.isEmpty()) Text(if (replyingTo != null) "Yanıtını yaz…" else "Yorum yaz…", style = HacimType.bodyM, color = c.textDisabled)
                        inner()
                    },
                )
            }
            HacimIconButton(
                HacimIcons.Send, "Gönder",
                { if (draft.isNotBlank() && !posting) { onSubmit(draft.trim()); draft = "" } },
                size = 48.dp, style = HacimIconButtonStyle.Brand,
            )
        }
    }
}
