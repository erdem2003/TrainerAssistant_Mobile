package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.BadgeDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class BadgesViewModel @Inject constructor(
    private val repository: FeatureRepository,
    private val socialRepository: SocialRepository,
) : ViewModel() {

    var badges by mutableStateOf<List<BadgeDto>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var sharing by mutableStateOf(false)
        private set

    /** Paylaşım sonucu, sheet'te tek satır. `null` = henüz paylaşılmadı. */
    var shareMessage by mutableStateOf<String?>(null)
        private set

    init {
        load()
    }

    fun load() {
        loading = true
        failed = false
        viewModelScope.launch {
            when (val result = repository.badges()) {
                is ApiResult.Success -> badges = result.data
                else -> failed = true
            }
            loading = false
        }
    }

    /** Rozet, fotoğrafsız bir motivasyon gönderisi olarak akışa gider (ADR 0016). */
    fun share(text: String) {
        if (sharing) return
        sharing = true
        shareMessage = null
        viewModelScope.launch {
            shareMessage = when (socialRepository.createMotivationPost(UUID.randomUUID().toString(), text, null, null)) {
                is ApiResult.Success -> "Akışta paylaşıldı."
                else -> "Paylaşılamadı, tekrar dene."
            }
            sharing = false
        }
    }

    fun clearShareMessage() {
        shareMessage = null
    }
}

/**
 * Sunucu kataloğundaki rozetin ekrandaki karşılığı (`analytics-service/app/badges.py`).
 * [target] sayılabilen hedeflerde "12 / 30" ilerlemesi için.
 */
private data class BadgeLook(
    @DrawableRes val art: Int,
    val title: String,
    val caption: String,
    val target: Int?,
    val earned: String,
    val goal: String,
)

private fun look(b: BadgeDto): BadgeLook = when (b.id) {
    "streak_7" -> BadgeLook(R.drawable.ill3d_medal, "7 gün seri", "7 gün üst üste", 7, "7 gün üst üste en az bir set tamamladın.", "7 gün üst üste en az bir set tamamla.")
    "streak_30" -> BadgeLook(R.drawable.ill3d_medal, "30 gün seri", "30 gün üst üste", 30, "30 gün boyunca her gün antrenman yaptın.", "30 gün üst üste antrenman yap.")
    "reps_100" -> BadgeLook(R.drawable.ill3d_trophy, "100 tekrar", "toplam", 100, "Toplam 100 tekrara ulaştın.", "Toplam 100 tekrara ulaş.")
    "reps_500" -> BadgeLook(R.drawable.ill3d_trophy, "500 tekrar", "toplam", 500, "Toplam 500 tekrara ulaştın.", "Toplam 500 tekrara ulaş.")
    "early_bird" -> BadgeLook(R.drawable.ill3d_calendar, "Erken kuş", "07:00 öncesi", null, "Sabah 07:00'den önce bir antrenman tamamladın.", "Sabah 07:00'den önce bir antrenman tamamla.")
    "night_owl" -> BadgeLook(R.drawable.ill3d_calendar, "Gece modu", "22:00 sonrası", null, "Gece 22:00'den sonra bir antrenman tamamladın.", "Gece 22:00'den sonra bir antrenman tamamla.")
    "clean_90" -> BadgeLook(R.drawable.ill3d_medal, "%90 temiz", "tek antrenmanda", null, "Bir antrenmanda tekrarlarının %90'ı hatasızdı.", "Bir antrenmanda tekrarlarının %90'ını hatasız yap.")
    "clean_95" -> BadgeLook(R.drawable.ill3d_trophy, "%95 temiz", "tek antrenmanda", null, "Bir antrenmanda tekrarlarının %95'i hatasızdı.", "Bir antrenmanda tekrarlarının %95'ini hatasız yap.")
    "first_squat" -> BadgeLook(R.drawable.ill3d_dumbbell, "İlk squat", "ilk squat setin", null, "İlk squat antrenmanını tamamladın.", "İlk squat antrenmanını tamamla.")
    else -> BadgeLook(R.drawable.ill3d_medal, b.label, "", null, b.label, b.label)
}

/** Kilitli rozette ilerleme: sayılabilen hedefte "12 / 30", diğerlerinde yüzde. */
private fun progressText(b: BadgeDto, l: BadgeLook): String {
    val p = b.progress.coerceIn(0f, 1f)
    return l.target?.let { "${(p * it).roundToInt()} / $it" } ?: "%${(p * 100).roundToInt()}"
}

/**
 * Başarımlar — Figma `İlerleme / Başarımlar` (43:479) + `Rozet detayı` (43:601).
 * Rozetler sunucuda türetiliyor (ADR 0012 ilkesi); katalog 9 rozet, Figma örneği 14.
 */
@Composable
fun BadgesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BadgesViewModel = hiltViewModel(),
) {
    BadgesContent(
        badges = viewModel.badges, loading = viewModel.loading, failed = viewModel.failed,
        onRetry = viewModel::load, onBack = onBack, modifier = modifier,
        sharing = viewModel.sharing, shareMessage = viewModel.shareMessage,
        onShare = viewModel::share, onSheetClosed = viewModel::clearShareMessage,
    )
}

@Composable
fun BadgesContent(
    badges: List<BadgeDto>,
    loading: Boolean,
    failed: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    sharing: Boolean = false,
    shareMessage: String? = null,
    onShare: (String) -> Unit = {},
    onSheetClosed: () -> Unit = {},
    initiallyOpen: String? = null,
) {
    val c = HacimTheme.colors
    var open by remember { mutableStateOf(initiallyOpen) }
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Başarımlar", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            when {
                loading && badges.isEmpty() -> {
                    HacimSkeleton(Modifier.size(140.dp, 26.dp))
                    repeat(3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                            repeat(3) { HacimSkeleton(Modifier.weight(1f).height(140.dp), HacimRadius.xl) }
                        }
                    }
                }
                failed -> HacimEmptyState(
                    R.drawable.ill3d_cloud_off, "Başarımlar yüklenemedi.",
                    "Bağlantını kontrol edip tekrar dene.", actionLabel = "Tekrar dene", onAction = onRetry,
                )
                else -> {
                    Text("${badges.count { it.unlocked }} / ${badges.size} rozet", style = HacimType.h2, color = c.textPrimary)
                    Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                        // Açılmışlar önce: Figma'da kilitliler en altta.
                        badges.sortedByDescending { it.unlocked }.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                                row.forEach { b -> BadgeTile(b, Modifier.weight(1f)) { open = b.id } }
                                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
    badges.firstOrNull { it.id == open }?.let { b ->
        val l = look(b)
        HacimSheet(onDismiss = { open = null; onSheetClosed() }) {
            Text(l.title, style = HacimType.h2, color = c.textPrimary)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                Image(painterResource(l.art), null, Modifier.size(160.dp).alpha(if (b.unlocked) 1f else 0.4f))
                Text(
                    if (b.unlocked) l.earned else "${l.goal} Şu an: ${progressText(b, l)}.",
                    style = HacimType.bodyM, color = c.textSecondary, modifier = Modifier.fillMaxWidth(),
                )
                if (shareMessage != null) Text(shareMessage, style = HacimType.caption, color = c.textBrand, modifier = Modifier.fillMaxWidth())
                if (b.unlocked) {
                    HacimButton(
                        "Sosyal akışa paylaş", { onShare("🏅 \"${l.title}\" rozetini kazandım! ${l.earned}") },
                        Modifier.fillMaxWidth(), icon = HacimIcons.Share, loading = sharing,
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeTile(b: BadgeDto, modifier: Modifier, onClick: () -> Unit) {
    val c = HacimTheme.colors
    val l = look(b)
    Column(
        modifier.clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSurface).clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = HacimSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
    ) {
        Image(painterResource(l.art), null, Modifier.size(80.dp).alpha(if (b.unlocked) 1f else 0.35f))
        Text(l.title, style = HacimType.bodyMStrong, color = if (b.unlocked) c.textPrimary else c.textDisabled, textAlign = TextAlign.Center)
        Text(if (b.unlocked) l.caption else progressText(b, l), style = HacimType.caption, color = c.textSecondary, textAlign = TextAlign.Center)
    }
}

/** Profilim'deki rozet şeridi için yalnızca illüstrasyon. */
internal fun badgeImage(id: String): Int = look(BadgeDto(id, "", "", true, 1f)).art
