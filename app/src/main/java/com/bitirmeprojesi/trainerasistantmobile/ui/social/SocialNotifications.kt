package com.bitirmeprojesi.trainerasistantmobile.ui.social

import com.bitirmeprojesi.trainerasistantmobile.ads.nativeAdItem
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.NotificationItem
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Bildirimler — Figma `Sosyal / Bildirimler` (46:1239) ve boş (46:1382).
 *
 * "Yeni" = bu ziyarette okunmamış olarak gelenler ([freshIds]); bölüm açılınca
 * sunucuda okundu yazılıyor ama satırlar bu ziyaret boyunca "Yeni" altında kalır.
 * Arkadaşlık isteği satırı, istek HÂLÂ bekliyorsa ([pendingFrom]) Kabul/Reddet taşır.
 *
 * Figma'daki "canlı antrenmana davet" ve yorum metni bildirimde YOK: davet
 * kalıcı bir bildirim değil (üstteki bant), yorum gövdesi bildirime yazılmıyor.
 */
@Composable
internal fun NotificationsSection(
    items: List<NotificationItem>,
    freshIds: Set<String>,
    pendingFrom: Set<String>,
    loading: Boolean,
    error: String?,
    onAccept: (userId: String) -> Unit,
    onReject: (userId: String) -> Unit,
    onRetry: () -> Unit,
    onOpen: (NotificationItem) -> Unit,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    val c = HacimTheme.colors
    when {
        items.isEmpty() && loading -> Column(
            modifier.fillMaxSize().padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) { repeat(4) { HacimSkeleton(Modifier.fillMaxWidth().height(72.dp), HacimRadius.xl) } }
        items.isEmpty() && error != null -> HacimEmptyState(
            R.drawable.ill3d_cloud_off, "Bildirimler alınamadı.", "Bağlantını kontrol edip tekrar dene.",
            modifier, actionLabel = "Tekrar dene", onAction = onRetry,
        )
        items.isEmpty() -> HacimEmptyState(
            R.drawable.ill3d_bell, "Her şey sakin.", "Beğeni, yorum ve istekler burada görünür.",
            modifier.padding(top = 120.dp),
        )
        else -> {
            val (fresh, older) = items.partition { it.id in freshIds }
            LazyColumn(
                modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.x3xl),
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
            ) {
                if (fresh.isNotEmpty()) {
                    item { SectionLabel("Yeni") }
                    items(fresh, key = { it.id }) { n -> NotificationRow(n, true, n.actorUserId in pendingFrom, now, onAccept, onReject, onOpen) }
                }
                nativeAdItem("notifications")
                if (older.isNotEmpty()) {
                    item { SectionLabel("Daha önce") }
                    items(older, key = { it.id }) { n -> NotificationRow(n, false, n.actorUserId in pendingFrom, now, onAccept, onReject, onOpen) }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = HacimType.caption, color = HacimTheme.colors.textSecondary, modifier = Modifier.padding(top = HacimSpacing.xs))
}

@Composable
private fun NotificationRow(
    n: NotificationItem,
    fresh: Boolean,
    pending: Boolean,
    now: Long,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit,
    onOpen: (NotificationItem) -> Unit,
) {
    val c = HacimTheme.colors
    val actor = n.actorDisplayName ?: "Silinmiş kullanıcı"
    val (icon, bg, fg) = when (n.type) {
        "FRIEND_REQUEST" -> Triple(HacimIcons.People, c.bgBrandSubtle, c.iconBrand)
        "FRIEND_ACCEPTED" -> Triple(HacimIcons.Check, c.bgSuccessSubtle, c.textSuccess)
        "POST_LIKED" -> Triple(HacimIcons.Heart, c.bgRewardSubtle, c.textReward)
        "POST_COMMENTED" -> Triple(HacimIcons.Comment, c.bgBrandSubtle, c.iconBrand)
        else -> Triple(HacimIcons.Bell, c.bgSurfaceMuted, c.iconSecondary)
    }
    val text = when (n.type) {
        "FRIEND_REQUEST" -> "$actor arkadaşlık isteği gönderdi"
        "FRIEND_ACCEPTED" -> "$actor isteğini kabul etti"
        "POST_LIKED" -> "$actor gönderini beğendi"
        "POST_COMMENTED" -> "$actor gönderine yorum yaptı"
        else -> "$actor ile ilgili yeni bir bildirim"
    }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HacimRadius.xl))
            .background(if (fresh) c.bgSurface else Color.Transparent)
            .then(if (n.type.startsWith("POST_")) Modifier.clickable { onOpen(n) } else Modifier)
            .padding(HacimSpacing.lg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(HacimRadius.md)).background(bg), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(20.dp), tint = fg)
            }
            Column(Modifier.weight(1f).padding(end = HacimSpacing.lg), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
                Text(text, style = HacimType.bodyM, color = c.textPrimary)
                Text("${timeAgo(n.createdAtEpochMs, now)} önce".replace("şimdi önce", "şimdi"), style = HacimType.caption, color = c.textSecondary)
                if (n.type == "FRIEND_REQUEST" && pending) {
                    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm), modifier = Modifier.padding(top = HacimSpacing.xs)) {
                        HacimButton("Kabul et", { onAccept(n.actorUserId) }, size = HacimButtonSize.M)
                        HacimButton("Reddet", { onReject(n.actorUserId) }, size = HacimButtonSize.M, style = HacimButtonStyle.Secondary)
                    }
                }
            }
        }
        if (fresh) Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(c.bgReward))
    }
}

