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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.SocialApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LeagueDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LeagueEntryDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LeagueResultDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * Herkese açık haftalık lig. Arkadaşı olmayan yeni kullanıcı da burada yarışır.
 * Kurallar sunucuda (`social-service/app/league.py`): 30 kişilik grup, ilk 5
 * yükselir, son 5 düşer; hafta Pazartesi 00:00 (TR) başlar.
 */
@HiltViewModel
class LeagueViewModel @Inject constructor(
    private val api: SocialApi,
    private val gson: Gson,
) : ViewModel() {
    var league by mutableStateOf<LeagueDto?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun load() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            when (val result = safeApiCall(gson) { api.league() }) {
                is ApiResult.Success -> { league = result.data; error = null }
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = "Bağlantı kurulamadı."
            }
            loading = false
        }
    }
}

fun tierName(tier: String): String = when (tier) {
    "BRONZE" -> "Bronz"
    "SILVER" -> "Gümüş"
    "GOLD" -> "Altın"
    "DIAMOND" -> "Elmas"
    else -> tier
}

@Composable
internal fun LeagueSection(
    onOpenProfile: (userId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LeagueViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }
    val league = viewModel.league
    when {
        league == null && viewModel.error != null -> HacimEmptyState(
            R.drawable.ill3d_cloud_off, "Lig yüklenemedi.", viewModel.error ?: "",
            modifier, actionLabel = "Tekrar dene", onAction = viewModel::load,
        )
        league == null -> Column(
            modifier.fillMaxSize().padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            HacimSkeleton(Modifier.fillMaxWidth().height(110.dp), HacimRadius.xl)
            repeat(4) { HacimSkeleton(Modifier.fillMaxWidth().height(60.dp), HacimRadius.xl) }
        }
        else -> LazyColumn(
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
        ) {
            item { LeagueHeader(league) }
            league.lastResult?.let { result -> item { LastResultBanner(result) } }
            val size = league.items.size
            items(league.items, key = { it.userId }) { e ->
                if (e.rank == league.promoteCount + 1 && size > league.promoteCount) ZoneLine("Yükselme hattı")
                if (league.demoteCount > 0 && e.rank == size - league.demoteCount + 1) ZoneLine("Düşme hattı")
                LeagueRow(e) { onOpenProfile(e.userId) }
            }
            nativeAdItem("league")
            item {
                Text(
                    "Puan = tekrar + temiz tekrar bonusu + aktif gün. Grubunda herkes aynı haftayla yarışır.",
                    style = HacimType.caption, color = HacimTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun LeagueHeader(league: LeagueDto) {
    val c = HacimTheme.colors
    val left = ((league.endsAt - System.currentTimeMillis()) / 3_600_000L).coerceAtLeast(0)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgBrandSubtle).padding(HacimSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
            Text("${tierName(league.tier)} ligi", style = HacimType.h2, color = c.textBrand)
            Text(
                "İlk ${league.promoteCount} üst lige çıkar" +
                    (if (league.demoteCount > 0) ", son ${league.demoteCount} düşer" else "") +
                    " · " + if (left >= 24) "${left / 24} gün ${left % 24} sa kaldı" else "$left sa kaldı",
                style = HacimType.caption, color = c.textSecondary,
            )
        }
        HacimBadge("${league.tiers.indexOf(league.tier) + 1}/${league.tiers.size}", HacimTone.Solid)
    }
}

@Composable
private fun LastResultBanner(result: LeagueResultDto) {
    val up = result.tierAfter != result.tierBefore &&
        listOf("BRONZE", "SILVER", "GOLD", "DIAMOND").indexOf(result.tierAfter) > listOf("BRONZE", "SILVER", "GOLD", "DIAMOND").indexOf(result.tierBefore)
    val text = when {
        up -> "Geçen hafta ${result.rank}. oldun, ${tierName(result.tierAfter)} ligine yükseldin!"
        result.tierAfter != result.tierBefore -> "Geçen hafta ${result.rank}. oldun, ${tierName(result.tierAfter)} ligine düştün. Bu hafta geri dön!"
        else -> "Geçen hafta ${result.groupSize} kişi içinde ${result.rank}. oldun, ${tierName(result.tierAfter)} liginde kaldın."
    }
    HacimBanner(HacimBannerType.Info, if (up) "Yükseldin!" else "Geçen hafta", text)
}

@Composable
private fun ZoneLine(label: String) {
    val c = HacimTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = HacimSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(c.borderStrong))
        Text(label, style = HacimType.label, color = c.textSecondary, modifier = Modifier.padding(horizontal = HacimSpacing.sm))
        Box(Modifier.weight(1f).height(1.dp).background(c.borderStrong))
    }
}

@Composable
private fun LeagueRow(e: LeagueEntryDto, onClick: () -> Unit) {
    val c = HacimTheme.colors
    val fg = if (e.isMe) c.textOnBrand else c.textPrimary
    val stripe: Color = when (e.zone) {
        "PROMOTE" -> c.bgSuccessSubtle
        "DEMOTE" -> c.bgRewardSubtle
        else -> Color.Transparent
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl))
            .background(if (e.isMe) c.bgBrand else c.bgSurface)
            .clickable(onClick = onClick)
            .padding(end = HacimSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(6.dp).height(56.dp).background(stripe))
        Text("${e.rank}", style = HacimType.h3, color = if (e.isMe) fg else c.textSecondary, modifier = Modifier.width(26.dp))
        HacimAvatar(initialsOf(e.displayName))
        Text(if (e.isMe) "Sen" else e.displayName, style = HacimType.bodyMStrong, color = fg, maxLines = 1, modifier = Modifier.weight(1f))
        Text(String.format(Locale("tr"), "%,d", e.score), style = HacimType.h3, color = fg)
    }
}
