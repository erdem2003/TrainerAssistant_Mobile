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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.LeaderboardEntry
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatarSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.time.LocalDate
import java.util.Locale

private const val SCORE_NOTE = "Skor = tekrar + temiz tekrar bonusu + aktif gün. Yalnızca arkadaşların arasında."

/**
 * Haftalık skor tablosu — Figma `Sosyal / Yarış` (46:898).
 *
 * Skor sunucudan geldiği gibi (`app/scoring.py`); istemci kendi hesabını yapmıyor.
 * Hafta pazartesi başlıyor (`SocialRepository.weeklyLeaderboard`), pazar gece biter.
 */
@Composable
internal fun LeaderboardSection(
    entries: List<LeaderboardEntry>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onFindFriends: () -> Unit,
    onOpenProfile: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val c = HacimTheme.colors
    var info by remember { mutableStateOf(false) }
    when {
        entries.isEmpty() && loading -> Column(
            modifier.fillMaxSize().padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            HacimSkeleton(Modifier.fillMaxWidth().height(200.dp), HacimRadius.xl)
            repeat(2) { HacimSkeleton(Modifier.fillMaxWidth().height(68.dp), HacimRadius.xl) }
        }
        entries.isEmpty() && error != null -> HacimEmptyState(
            R.drawable.ill3d_cloud_off, "Skor tablosu alınamadı.", "Bağlantını kontrol edip tekrar dene.",
            modifier, actionLabel = "Tekrar dene", onAction = onRetry,
        )
        entries.size <= 1 -> HacimEmptyState(
            R.drawable.ill3d_trophy, "Yarış arkadaşlarla başlar.",
            "Arkadaş ekle; haftalık skorlarınız burada yan yana görünür.",
            modifier, actionLabel = "Arkadaş bul", onAction = onFindFriends,
        )
        else -> LazyColumn(
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Bu hafta", style = HacimType.h2, color = c.textPrimary)
                        val left = 7 - today.dayOfWeek.value
                        Text(
                            "Pazar 23:59’da sıfırlanır · " + if (left == 0) "bugün bitiyor" else "$left gün kaldı",
                            style = HacimType.caption, color = c.textSecondary,
                        )
                    }
                    HacimIconButton(HacimIcons.Info, "Skor nasıl hesaplanır", { info = true })
                }
            }
            item { Podium(entries.take(3), onOpenProfile) }
            items(entries.drop(3), key = { it.userId }) { e -> RankRow(e) { onOpenProfile(e.userId) } }
            nativeAdItem("leaderboard")
            item { Text(SCORE_NOTE, style = HacimType.caption, color = c.textSecondary) }
        }
    }
    if (info) {
        HacimSheet({ info = false }) {
            Text("Skor nasıl hesaplanır?", style = HacimType.h2, color = c.textPrimary)
            Text(SCORE_NOTE, style = HacimType.bodyM, color = c.textSecondary)
            Text("Her pazartesi sıfırlanır; hafta pazar 23:59’da biter.", style = HacimType.bodyM, color = c.textSecondary)
        }
    }
}

/** İlk üç: 2 · 1 · 3 dizilişi, birinci en yüksek ve dolu kobalt. */
@Composable
private fun Podium(top: List<LeaderboardEntry>, onOpenProfile: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = HacimSpacing.sm), verticalAlignment = Alignment.Bottom) {
        listOf(1 to 90.dp, 0 to 120.dp, 2 to 70.dp).forEach { (i, height) ->
            val e = top.getOrNull(i)
            Box(Modifier.weight(1f)) {
                if (e != null) PodiumColumn(e, height, first = i == 0, Modifier.clickable { onOpenProfile(e.userId) })
            }
        }
    }
}

@Composable
private fun PodiumColumn(e: LeaderboardEntry, height: Dp, first: Boolean, modifier: Modifier) {
    val c = HacimTheme.colors
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
        HacimAvatar(initialsOf(e.displayName), size = HacimAvatarSize.L, ring = e.isMe)
        Text(if (e.isMe) "Sen" else e.displayName.substringBefore(' '), style = HacimType.bodyMStrong, color = c.textPrimary, maxLines = 1)
        Column(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(topStart = HacimRadius.lg, topEnd = HacimRadius.lg))
                .background(if (first) c.bgBrand else c.bgBrandSubtle)
                .padding(top = HacimSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val fg = if (first) c.textOnBrand else c.textBrand
            Text("${e.rank}", style = HacimType.h1, color = fg)
            Text(e.score.formatScore(), style = HacimType.label, color = fg)
        }
    }
}

@Composable
private fun RankRow(e: LeaderboardEntry, onClick: () -> Unit) {
    val c = HacimTheme.colors
    val fg = if (e.isMe) c.textOnBrand else c.textPrimary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HacimRadius.xl))
            .background(if (e.isMe) c.bgBrand else c.bgSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${e.rank}", style = HacimType.h2, color = if (e.isMe) fg else c.textSecondary, modifier = Modifier.width(24.dp))
        HacimAvatar(initialsOf(e.displayName))
        Column(Modifier.weight(1f)) {
            Text(if (e.isMe) "Sen" else e.displayName, style = HacimType.bodyMStrong, color = fg, maxLines = 1)
            Text("${e.totalReps} tekrar · ${e.activeDays} aktif gün", style = HacimType.caption, color = fg.copy(alpha = 0.8f))
        }
        Text(e.score.formatScore(), style = HacimType.h2, color = fg)
    }
}

private fun Int.formatScore(): String = String.format(Locale("tr"), "%,d", this)
