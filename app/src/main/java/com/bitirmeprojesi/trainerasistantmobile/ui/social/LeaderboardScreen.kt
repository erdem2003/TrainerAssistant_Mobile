package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.data.repository.LeaderboardEntry
import com.bitirmeprojesi.trainerasistantmobile.ui.components.InitialsAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens

/**
 * Haftalık skor tablosu (ADR 0014, Faz S5).
 *
 * Skor formülü sunucudan geldiği gibi gösteriliyor — istemci kendi hesabını
 * yapmıyor (`app/scoring.py`, "UI kendi hesaplamasın"). `is_me` satırı
 * vurgulanıyor, tek satırlık tablo (arkadaşsız kullanıcı) hata değil normal
 * durum.
 */
@Composable
fun LeaderboardScreen(viewModel: SocialViewModel, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            viewModel.leaderboardLoading && viewModel.leaderboard.isEmpty() -> CircularProgressIndicator(
                color = NabizColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.leaderboardError != null && viewModel.leaderboard.isEmpty() -> Text(
                text = viewModel.leaderboardError.orEmpty(),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = NabizDimens.ScreenPadding),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = NabizDimens.ScreenPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        text = "BU HAFTA · her tekrar 1 puan, hatasız tekrar +1, her aktif gün +15",
                        color = NabizColors.MutedMore,
                        fontFamily = NabizBody,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                items(viewModel.leaderboard, key = { it.userId }) { entry ->
                    LeaderboardRow(entry)
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(entry: LeaderboardEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(if (entry.isMe) NabizColors.Accent.copy(alpha = 0.12f) else NabizColors.Card)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = when (entry.rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> entry.rank.toString() },
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Bold,
            fontSize = if (entry.rank <= 3) 16.sp else 15.sp,
            modifier = Modifier.width(28.dp),
        )
        InitialsAvatar(displayName = entry.displayName, avatarSeed = entry.avatarSeed)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.displayName,
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = "${entry.totalReps} tekrar · ${entry.activeDays} gün",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 11.sp,
            )
        }
        Text(
            text = entry.score.toString(),
            color = NabizColors.Accent,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
        )
    }
}
