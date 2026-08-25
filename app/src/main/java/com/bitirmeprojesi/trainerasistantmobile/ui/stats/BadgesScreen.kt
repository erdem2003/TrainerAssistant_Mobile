package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.BadgeDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

// Nabiz redesign (Figma node 76:29, "Nabız · 26 — Başarımlar") ile birebir.
private val BG = NabizColors.Background
private val CARD = NabizColors.Card
private val ACC = NabizColors.Accent
private val TRACK = Color.White.copy(alpha = 0.12f)

@HiltViewModel
class BadgesViewModel @Inject constructor(
    private val repository: FeatureRepository,
) : ViewModel() {

    var badges by mutableStateOf<List<BadgeDto>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun load() {
        loading = true
        error = null
        viewModelScope.launch {
            when (val result = repository.badges()) {
                is ApiResult.Success -> badges = result.data
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Başarımlar alınamadı."
            }
            loading = false
        }
    }
}

@Composable
fun BadgesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BadgesViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier = modifier.fillMaxSize().background(BG)) {
        when {
            viewModel.loading && viewModel.badges.isEmpty() -> CircularProgressIndicator(
                color = ACC,
                strokeWidth = 2.dp,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )

            viewModel.error != null -> Text(
                text = viewModel.error.orEmpty(),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 22.dp),
            )

            else -> BadgesContent(viewModel.badges)
        }

        BackButton(onClick = onBack, modifier = Modifier.padding(22.dp))
    }
}

@Composable
private fun BadgesContent(badges: List<BadgeDto>) {
    val unlocked = badges.count { it.unlocked }
    val next = badges.filter { !it.unlocked }.maxByOrNull { it.progress }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 78.dp, bottom = 32.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(11.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(3) }) {
            Column {
                Text(
                    "Başarımlar",
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${badges.size} rozetten $unlocked'ini kazandın",
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(TRACK),
                ) {
                    val ratio = if (badges.isEmpty()) 0f else unlocked.toFloat() / badges.size
                    Box(
                        Modifier
                            .fillMaxWidth(ratio.coerceIn(0.02f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ACC),
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        items(badges) { badge -> BadgeCell(badge) }

        if (next != null) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(3) }) {
                Spacer(Modifier.height(16.dp))
                NextBadgeCard(next)
            }
        }
    }
}

@Composable
private fun BadgeCell(badge: BadgeDto) {
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(CARD),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(
            badge.emoji,
            fontSize = 32.sp,
            modifier = Modifier.alpha(if (badge.unlocked) 1f else 0.2f),
        )
    }
}

@Composable
private fun NextBadgeCard(badge: BadgeDto) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CARD)
            .padding(20.dp),
    ) {
        Text(
            "SIRADAKİ ROZET · ${badge.emoji} ${badge.label}".uppercase(),
            color = ACC,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "%${(badge.progress * 100).toInt()} tamamlandı — devam et!",
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontSize = 13.sp,
        )
    }
}
