package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanRepository
import com.bitirmeprojesi.trainerasistantmobile.reminder.ReminderCoordinator
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * C4 — hazır program şablonları.
 *
 * ★ YENİ TABLO YOK, YENİ UÇ YOK ★
 * Şablon yalnızca `PUT /v1/plan` gövdesini kurmanın bir kısayolu; kataloğun
 * kendisi kod, veri değil (rakip sayısı üç egzersizle sınırlı). Uygulanınca
 * yazılan kalemler mevcut `plan_items`'tan farksız — tamamlanma yine
 * kayıtlardan türetiliyor (ADR 0012 değişmiyor).
 */
data class ProgramTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val badge: String,
    val color: Color,
    val items: List<Triple<String, Int, String?>>, // exerciseId, targetReps, saat("HH:mm")
)

private val TEMPLATES = listOf(
    ProgramTemplate(
        id = "beginner",
        title = "Başlangıç",
        subtitle = "4 hafta · haftada 3 gün",
        description = "Şınav 3×10 · Mekik 3×12 · Squat 3×12",
        badge = "YENİ BAŞLAYAN",
        color = NabizColors.Accent,
        items = listOf(
            Triple("push_up", 10, "08:00"),
            Triple("sit_up", 12, "08:10"),
            Triple("squat", 12, "08:20"),
        ),
    ),
    ProgramTemplate(
        id = "endurance",
        title = "Dayanıklılık",
        subtitle = "6 hafta · haftada 4 gün",
        description = "Şınav 4×20 · Mekik 4×25 · Squat 4×20",
        badge = "ORTA",
        color = NabizColors.Accent,
        items = listOf(
            Triple("push_up", 20, "07:30"),
            Triple("sit_up", 25, "07:45"),
            Triple("squat", 20, "08:00"),
        ),
    ),
    ProgramTemplate(
        id = "form_focus",
        title = "Form odaklı",
        subtitle = "4 hafta · haftada 3 gün",
        description = "Az tekrar, yavaş tempo, %95 temiz hedefi",
        badge = "HER SEVİYE",
        color = NabizColors.Accent,
        items = listOf(
            Triple("push_up", 8, null),
            Triple("sit_up", 10, null),
            Triple("squat", 10, null),
        ),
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
    if (applied != null) {
        androidx.compose.runtime.LaunchedEffect(applied) { onApplied() }
    }

    Box(modifier = modifier.fillMaxSize().background(NabizColors.Background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = NabizDimens.ScreenPadding,
                end = NabizDimens.ScreenPadding,
                top = 55.dp,
                bottom = 32.dp,
            ),
        ) {
            item {
                BackButton(onClick = onBack)
                Spacer(Modifier.height(20.dp))
                Text(
                    "Hazır Programlar",
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                )
                Spacer(Modifier.height(16.dp))
                viewModel.error?.let {
                    Text(it, color = NabizColors.Error, fontFamily = NabizBody, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                }
            }

            items(TEMPLATES) { template ->
                TemplateCard(
                    template = template,
                    applying = viewModel.applying == template.id,
                    onApply = { viewModel.apply(template) },
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TemplateCard(template: ProgramTemplate, applying: Boolean, onApply: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadiusLarge))
            .background(NabizColors.Card)
            .padding(20.dp),
    ) {
        Text(template.title, color = NabizColors.OnDark, fontFamily = NabizBody, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Text(template.subtitle, color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .border(width = 1.5.dp, color = NabizColors.Accent, shape = RoundedCornerShape(12.dp))
                .clickable(enabled = !applying, onClick = onApply)
                .padding(horizontal = 18.dp, vertical = 6.dp),
        ) {
            Text(
                if (applying) "UYGULANIYOR…" else "UYGULA",
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
            )
        }
    }
}
