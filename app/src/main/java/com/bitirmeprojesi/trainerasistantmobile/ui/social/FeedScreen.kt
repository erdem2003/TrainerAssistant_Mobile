package com.bitirmeprojesi.trainerasistantmobile.ui.social

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimConfirmDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Akış — Figma `Sosyal / Akış` (45:2), boş (45:350), yükleniyor (45:445).
 *
 * Paylaşım girişi HER ZAMAN en üstte: yalnızca boş akışta görünen bir eylem,
 * akış dolunca bir daha bulunamazdı. Motivasyon gönderisi (ADR 0016) buradan;
 * antrenman gönderisi bir `workout_id` ister (ADR 0012), özet/geçmişten paylaşılır.
 */
@Composable
internal fun FeedSection(
    posts: List<Post>,
    loading: Boolean,
    error: String?,
    hasMore: Boolean,
    myName: String,
    loadingClip: Boolean,
    onCompose: () -> Unit,
    onFindFriends: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onLike: (Post) -> Unit,
    onOpen: (Post) -> Unit,
    onPlayClip: (Post) -> Unit,
    onOpenAuthor: (Post) -> Unit,
    modifier: Modifier = Modifier,
    photo: @Composable (Post) -> Unit = {},
    myUserId: String? = null,
    onDelete: (Post) -> Unit = {},
) {
    when {
        posts.isEmpty() && loading -> Column(
            modifier.fillMaxSize().padding(horizontal = HacimSpacing.screen).padding(top = HacimSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) { repeat(3) { PostSkeleton() } }

        posts.isEmpty() && error != null -> HacimEmptyState(
            R.drawable.ill3d_cloud_off, "Akış yüklenemedi.", "Bağlantını kontrol edip tekrar dene.",
            modifier, actionLabel = "Tekrar dene", onAction = onRetry,
        )

        posts.isEmpty() -> Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            HacimEmptyState(
                R.drawable.ill3d_bubble, "Akışın henüz sessiz.",
                "Kullanıcı adıyla arkadaş ekle ya da ilk motivasyon gönderini paylaş.",
                Modifier.padding(top = 96.dp), actionLabel = "Arkadaş bul", onAction = onFindFriends,
            )
            HacimButton("Gönderi paylaş", onCompose, style = HacimButtonStyle.Ghost)
        }

        else -> LazyColumn(
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            item { ComposeEntry(myName, onCompose) }
            itemsIndexed(posts, key = { _, post -> post.id }) { index, post ->
                PostCard(
                    post, loadingClip,
                    onLike = { onLike(post) }, onOpen = { onOpen(post) },
                    onPlayClip = { onPlayClip(post) }, onOpenAuthor = { onOpenAuthor(post) },
                    photo = { photo(post) },
                    onDelete = if (post.authorUserId == myUserId) ({ onDelete(post) }) else null,
                )
                // Yerel reklam: 3. gönderiden sonra, sonra her 6 gönderide bir.
                if (index == 2 || (index > 2 && (index - 2) % 6 == 0)) {
                    com.bitirmeprojesi.trainerasistantmobile.ads.NativeAdCard(Modifier.padding(top = HacimSpacing.md))
                }
            }
            if (hasMore) item {
                HacimButton(if (loading) "Yükleniyor…" else "Daha fazla göster", onLoadMore, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, enabled = !loading)
            }
        }
    }
}

/** Figma `Paylaşım girişi`: avatar + yer tutucu + fotoğraf ikonu, dokununca oluşturucu açılır. */
@Composable
private fun ComposeEntry(myName: String, onCompose: () -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HacimRadius.xl))
            .background(c.bgSurface)
            .clickable(role = Role.Button, onClick = onCompose)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HacimAvatar(initialsOf(myName))
        Text("Bugün seni ne motive etti?", style = HacimType.bodyM, color = c.textDisabled, modifier = Modifier.weight(1f))
        Icon(HacimIcons.Photo, null, Modifier.size(24.dp), tint = c.iconBrand)
    }
}

/**
 * Figma `PostCard` (19:388): Workout / Motivation / Photo / Clip.
 *
 * Figma'daki tekrar şeridi (hatalı tekrarın YERİ) ve süre akışta YOK — gönderi
 * yalnızca toplamları taşıyor (`total_reps`, `reps_with_errors`, `total_sets`).
 * Hataların sırasını uydurmak yerine üçüncü kutu set sayısını gösteriyor.
 */
@Composable
internal fun PostCard(
    post: Post,
    loadingClip: Boolean,
    onLike: () -> Unit,
    onOpen: () -> Unit,
    onPlayClip: () -> Unit,
    onOpenAuthor: () -> Unit,
    modifier: Modifier = Modifier,
    photo: @Composable () -> Unit = {},
    /** Yalnız KENDİ gönderinde dolu — menüde "Gönderiyi sil" çıkar. */
    onDelete: (() -> Unit)? = null,
) {
    val c = HacimTheme.colors
    val context = LocalContext.current
    val workout = post.postType == "WORKOUT"
    Column(
        modifier
            .fillMaxWidth()
            .hacimCard(HacimRadius.x2xl, c.bgSurface)
            .clickable(onClick = onOpen)
            .padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            HacimAvatar(initialsOf(post.authorDisplayName), Modifier.clickable(onClick = onOpenAuthor))
            Column(Modifier.weight(1f)) {
                Text(post.authorDisplayName, style = HacimType.bodyMStrong, color = c.textPrimary)
                Text(
                    "@${post.authorUsername} · ${timeAgo(post.createdAtEpochMs)} · ${if (workout) "antrenman" else "motivasyon"}",
                    style = HacimType.caption, color = c.textSecondary,
                )
            }
            var menu by remember { mutableStateOf(false) }
            var confirmDelete by remember { mutableStateOf(false) }
            Box {
                Icon(HacimIcons.More, "Diğer", Modifier.size(20.dp).clickable { menu = true }, tint = c.iconPrimary)
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Profili gör", style = HacimType.bodyM) }, { menu = false; onOpenAuthor() })
                    if (onDelete != null) {
                        DropdownMenuItem({ Text("Gönderiyi sil", style = HacimType.bodyM, color = c.textError) }, { menu = false; confirmDelete = true })
                    }
                }
            }
            if (confirmDelete && onDelete != null) {
                HacimConfirmDialog(
                    title = "Gönderi silinsin mi?",
                    body = "Beğeniler ve yorumlarla birlikte kalıcı olarak silinir.",
                    confirmLabel = "Sil",
                    dismissLabel = "Vazgeç",
                    destructive = true,
                    onConfirm = { confirmDelete = false; onDelete() },
                    onDismiss = { confirmDelete = false },
                )
            }
        }

        if (workout) {
            val reps = post.totalReps ?: 0
            val clean = if (reps > 0) ((reps - (post.repsWithErrors ?: 0)) * 100f / reps).roundToInt() else null
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                PostStat("$reps", exerciseLabel(post.exerciseId.orEmpty()).lowercase(Locale("tr")), c.bgBrand, c.textOnBrand, Modifier.weight(1f))
                PostStat(clean?.let { "%$it" } ?: "—", "temiz", c.bgBrandSubtle, c.textBrand, Modifier.weight(1f))
                PostStat("${post.totalSets ?: 0}", "set", c.bgRewardSubtle, c.textReward, Modifier.weight(1f))
            }
        }
        if (post.note.isNotBlank()) Text(post.note, style = HacimType.bodyL, color = c.textPrimary)
        if (post.hasPhoto) photo()
        if (post.hasClip) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(HacimRadius.md))
                    .background(c.bgInverse)
                    .clickable(enabled = !loadingClip, role = Role.Button, onClick = onPlayClip)
                    .padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(HacimIcons.Replay, null, Modifier.size(20.dp), tint = c.textInverse)
                Text(
                    if (loadingClip) "Klip yükleniyor…" else "Hatalı tekrarın iskelet klibi",
                    style = HacimType.bodyMStrong, color = c.textInverse, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.xl), verticalAlignment = Alignment.CenterVertically) {
            PostAction(if (post.likedByMe) HacimIcons.HeartFilled else HacimIcons.Heart, post.likeCount.formatCount(), c.textReward, onLike, if (post.likedByMe) "Beğeniyi kaldır" else "Beğen")
            PostAction(HacimIcons.Comment, post.commentCount.formatCount(), c.iconPrimary, onOpen, "Yorumlar")
            val exercise = exerciseLabel(post.exerciseId.orEmpty()).lowercase(Locale("tr"))
            PostAction(HacimIcons.Share, null, c.iconPrimary, {
                val text = if (workout) "${post.authorDisplayName} nabız'da ${post.totalReps ?: 0} $exercise yaptı."
                else post.note.ifBlank { "${post.authorDisplayName} nabız'da bir gönderi paylaştı." }
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, null))
            }, "Paylaş")
        }
    }
}

/** Figma'daki "1.204" biçimi — binlik ayırıcı nokta. */
private fun Int.formatCount(): String = String.format(Locale("tr"), "%,d", this)

@Composable
private fun PostStat(value: String, label: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(HacimRadius.lg)).background(bg).padding(HacimSpacing.md)) {
        Text(value, style = HacimType.numericM, color = fg, maxLines = 1)
        Text(label, style = HacimType.caption, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PostAction(icon: androidx.compose.ui.graphics.vector.ImageVector, count: String?, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit, description: String) {
    Row(
        Modifier.clip(RoundedCornerShape(HacimRadius.sm)).clickable(role = Role.Button, onClick = onClick).padding(vertical = HacimSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, description, Modifier.size(20.dp), tint = tint)
        if (count != null) Text(count, style = HacimType.bodyMStrong, color = HacimTheme.colors.textPrimary)
    }
}

@Composable
private fun PostSkeleton() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(HacimTheme.colors.bgSurface).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            HacimSkeleton(Modifier.size(44.dp), HacimRadius.md)
            Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                HacimSkeleton(Modifier.size(120.dp, 12.dp))
                HacimSkeleton(Modifier.size(80.dp, 10.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            repeat(3) { HacimSkeleton(Modifier.weight(1f).height(56.dp), HacimRadius.lg) }
        }
        HacimSkeleton(Modifier.fillMaxWidth(0.6f).height(8.dp))
    }
}
