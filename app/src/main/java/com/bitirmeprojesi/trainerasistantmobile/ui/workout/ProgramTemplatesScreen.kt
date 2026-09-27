package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanRepository
import com.bitirmeprojesi.trainerasistantmobile.reminder.ReminderCoordinator
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimConfirmDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * C4 — hazır program şablonları. Figma `Program / Şablonlar` (33:608) + `Şablon uygula` (33:696).
 *
 * ★ YENİ TABLO YOK, YENİ UÇ YOK ★
 * Şablon yalnızca `PUT /v1/plan` gövdesini kurmanın bir kısayolu; kataloğun
 * kendisi kod, veri değil. Uygulanınca yazılan kalemler mevcut `plan_items`'tan
 * farksız — tamamlanma yine kayıtlardan türetiliyor (ADR 0012 değişmiyor).
 *
 * ★ YALNIZ BUGÜN ★ Sunucu planı gün gün tutuyor ve şablon bugünün planını yazıyor.
 * Figma'nın onay metnindeki "önümüzdeki 4 hafta" davranışı yok; metin gerçeği söylüyor.
 */
data class ProgramTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    /** `null` = rozet yok. */
    val badge: String?,
    /** Haftanın hangi günleri (0 = Pazartesi) — kart şeridi. */
    val days: Set<Int>,
    val items: List<Triple<String, Int, String?>>, // exerciseId, targetReps, saat("HH:mm")
)

internal val TEMPLATES = listOf(
    ProgramTemplate(
        id = "beginner", title = "Başlangıç", subtitle = "4 hafta · haftada 3 gün",
        description = "Şınav, squat, mekik · form öğrenme", badge = "Önerilen", days = setOf(0, 2, 4),
        items = listOf(Triple("push_up", 10, "08:00"), Triple("sit_up", 12, "08:10"), Triple("squat", 12, "08:20")),
    ),
    ProgramTemplate(
        id = "endurance", title = "Dayanıklılık", subtitle = "6 hafta · haftada 4 gün",
        description = "Yüksek tekrar, kısa dinlenme", badge = null, days = setOf(0, 2, 4, 5),
        items = listOf(Triple("push_up", 20, "07:30"), Triple("sit_up", 25, "07:45"), Triple("squat", 20, "08:00")),
    ),
    ProgramTemplate(
        id = "form_focus", title = "Form odaklı", subtitle = "4 hafta · haftada 3 gün",
        description = "Yavaş tempo, temiz tekrar hedefi", badge = null, days = setOf(0, 2, 4),
        items = listOf(Triple("push_up", 8, null), Triple("sit_up", 10, null), Triple("squat", 10, null)),
    ),
)

@HiltViewModel
class ProgramTemplatesViewModel @Inject constructor(
    private val repository: PlanRepository,
    private val reminderCoordinator: ReminderCoordinator,
) : ViewModel() {

    var applying by mutableStateOf<String?>(null)
        private set
    var appliedId by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun apply(template: ProgramTemplate) {
        applying = template.id
        error = null
        viewModelScope.launch {
            val items = template.items.map { (exerciseId, reps, time) ->
                PlanItem(
                    id = "",
                    exerciseId = exerciseId,
                    targetReps = reps,
                    doneReps = 0,
                    scheduledTime = time?.let { java.time.LocalTime.parse(it) },
                    completed = false,
                )
            }
            when (val result = repository.save(LocalDate.now(), items)) {
                is ApiResult.Success -> {
                    reminderCoordinator.reschedule(result.data)
                    appliedId = template.id
                }
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Program uygulanamadı."
            }
            applying = null
        }
    }
}

@Composable
fun ProgramTemplatesScreen(
    onBack: () -> Unit,
    onApplied: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramTemplatesViewModel = hiltViewModel(),
) {
    val applied = viewModel.appliedId
    if (applied != null) LaunchedEffect(applied) { onApplied() }
    ProgramTemplatesContent(
        applying = viewModel.applying, error = viewModel.error,
        onApply = viewModel::apply, onBack = onBack, modifier = modifier,
    )
}

@Composable
fun ProgramTemplatesContent(
    applying: String?,
    error: String?,
    onApply: (ProgramTemplate) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initiallyConfirming: String? = null,
) {
    val c = HacimTheme.colors
    var confirm by remember { mutableStateOf(TEMPLATES.firstOrNull { it.id == initiallyConfirming }) }
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Hazır programlar", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Text(
                "Hedefine uygun bir şablon seç; bugünün planına yazılır, istediğin zaman düzenlersin.",
                style = HacimType.bodyM, color = c.textSecondary,
            )
            if (error != null) HacimBanner(HacimBannerType.Error, "Program uygulanamadı", error)
            TEMPLATES.forEach { t -> TemplateCard(t) { confirm = t } }
        }
    }
    confirm?.let { t ->
        HacimConfirmDialog(
            title = "${t.title} programı uygulansın mı?",
            body = "Bugünün planı bu şablondaki ${t.items.size} egzersizle değiştirilir. Sonra Program sekmesinden düzenleyebilirsin.",
            confirmLabel = "Programı uygula",
            onConfirm = { onApply(t); confirm = null },
            onDismiss = { confirm = null },
            loading = applying == t.id,
        )
    }
}

@Composable
private fun TemplateCard(t: ProgramTemplate, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl)).background(c.bgSurface).clickable(onClick = onClick).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t.title, style = HacimType.h2, color = c.textPrimary, modifier = Modifier.weight(1f))
            t.badge?.let { HacimBadge(it, HacimTone.Brand) }
        }
        Text(t.subtitle, style = HacimType.bodyMStrong, color = c.textBrand)
        Text(t.description, style = HacimType.bodyM, color = c.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(7) { d -> Box(Modifier.size(36.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(if (d in t.days) c.bgBrand else c.borderDefault)) }
        }
    }
}
