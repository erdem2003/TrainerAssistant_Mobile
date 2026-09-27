package com.bitirmeprojesi.trainerasistantmobile.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListGroup
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListItem
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class MeasurementsViewModel @Inject constructor(
    private val repository: FeatureRepository,
    private val users: UserRepository,
) : ViewModel() {

    var entries by mutableStateOf<List<MeasurementDto>>(emptyList())
        private set
    var heightCm by mutableStateOf<Float?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    fun load() {
        loading = true
        error = null
        viewModelScope.launch {
            val to = LocalDate.now()
            val from = to.minusWeeks(12)
            when (val result = repository.measurementRange(from, to)) {
                is ApiResult.Success -> entries = result.data.sortedBy { it.date }
                is ApiResult.NetworkError -> error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Ölçüm geçmişi alınamadı."
            }
            loading = false
        }
        // Boy ölçüm tablosunda yok, profilde (onboarding'de girilen).
        viewModelScope.launch {
            val p = users.getProfile()
            if (p is ApiResult.Success) heightCm = p.data.heightCm
        }
    }

    fun addMeasurement(weightKg: Float?, waistCm: Float?, armCm: Float?) {
        if (weightKg == null && waistCm == null && armCm == null) return
        saving = true
        viewModelScope.launch {
            repository.setMeasurement(LocalDate.now(), weightKg, waistCm, armCm)
            saving = false
            load()
        }
    }
}

/** Figma `Ayarlar / Vücut ölçüleri` (50:531). */
@Composable
fun MeasurementsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeasurementsViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }
    var adding by remember { mutableStateOf(false) }
    MeasurementsContent(viewModel.entries, viewModel.heightCm, viewModel.loading, viewModel.error, onBack, { adding = true }, viewModel::load, modifier)
    if (adding) {
        AddMeasurementSheet(viewModel.saving, onSave = { w, waist, arm -> viewModel.addMeasurement(w, waist, arm); adding = false }, onDismiss = { adding = false })
    }
}

@Composable
internal fun MeasurementsContent(
    entries: List<MeasurementDto>,
    heightCm: Float?,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val c = HacimTheme.colors
    val weights = entries.mapNotNull { e -> e.weightKg?.let { LocalDate.parse(e.date) to it } }
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Vücut ölçüleri", onBack)
        when {
            entries.isEmpty() && loading -> Column(Modifier.padding(horizontal = HacimSpacing.screen), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                HacimSkeleton(Modifier.fillMaxWidth().height(82.dp), HacimRadius.lg)
                HacimSkeleton(Modifier.fillMaxWidth().height(160.dp), HacimRadius.xl)
            }
            entries.isEmpty() && error != null -> HacimEmptyState(
                R.drawable.ill3d_cloud_off, "Ölçümler alınamadı.", "Bağlantını kontrol edip tekrar dene.",
                Modifier.weight(1f), actionLabel = "Tekrar dene", onAction = onRetry,
            )
            entries.isEmpty() -> HacimEmptyState(
                R.drawable.ill3d_calendar, "Henüz ölçüm yok.", "Kilonu haftada bir kaydet; değişim burada çizilir.",
                Modifier.weight(1f), actionLabel = "Ölçüm ekle", onAction = onAdd,
            )
            else -> Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen),
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
            ) {
                val last = weights.lastOrNull()
                // Karşılaştırma: son 30 gündeki ilk ölçüme göre.
                val base = weights.firstOrNull { ChronoUnit.DAYS.between(it.first, today) <= 30 }
                val delta = if (last != null && base != null && base != last) last.second - base.second else null
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HacimStatTile(
                        last?.let { "${formatted(it.second)} kg" } ?: "—", "kilo",
                        if (delta != null && base != null && last != null) {
                            "${if (delta <= 0) "−" else "+"}${formatted(abs(delta))} kg · ${ChronoUnit.DAYS.between(base.first, last.first)} gün"
                        } else "ilk ölçüm",
                        Modifier.weight(1f), tone = HacimStatTone.Brand,
                    )
                    HacimStatTile(heightCm?.let { "${formatted(it)} cm" } ?: "—", "boy", "—", Modifier.weight(1f))
                }
                if (weights.size >= 2) {
                    Column(Modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg), verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                        Text("Kilo · son 8 hafta", style = HacimType.bodyMStrong, color = c.textPrimary)
                        WeightLine(weights.filter { ChronoUnit.WEEKS.between(it.first, today) < 8 }.map { it.second })
                    }
                }
                HacimListGroup("Geçmiş") {
                    entries.asReversed().forEach { e ->
                        val date = LocalDate.parse(e.date).format(DateTimeFormatter.ofPattern("d MMM", Locale("tr")))
                        val extra = listOfNotNull(e.waistCm?.let { "bel ${formatted(it)} cm" }, e.armCm?.let { "kol ${formatted(it)} cm" }).joinToString(" · ")
                        HacimListItem(
                            date, subtitle = extra.ifEmpty { null }, leadingIcon = HacimIcons.Target,
                            trailing = { Text(e.weightKg?.let { "${formatted(it)} kg" } ?: "—", style = HacimType.bodyMStrong, color = c.textBrand) },
                        )
                    }
                }
                Spacer(Modifier.height(HacimSpacing.lg))
            }
        }
        if (entries.isNotEmpty()) {
            HacimButton("Ölçüm ekle", onAdd, Modifier.fillMaxWidth().padding(HacimSpacing.screen), icon = HacimIcons.Plus)
        }
    }
}

@Composable
private fun WeightLine(values: List<Float>) {
    val brand = HacimTheme.colors.bgBrand
    Canvas(Modifier.fillMaxWidth().height(100.dp)) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val span = (values.max() - min).takeIf { it > 0f } ?: 1f
        val step = size.width / (values.size - 1)
        val pad = 8.dp.toPx()
        val path = Path()
        values.forEachIndexed { i, v ->
            val p = Offset(i * step, pad + (1f - (v - min) / span) * (size.height - 2 * pad))
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, brand, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val lastY = pad + (1f - (values.last() - min) / span) * (size.height - 2 * pad)
        drawCircle(brand, 4.dp.toPx(), Offset(size.width, lastY))
    }
}

@Composable
private fun AddMeasurementSheet(saving: Boolean, onSave: (Float?, Float?, Float?) -> Unit, onDismiss: () -> Unit) {
    var weight by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    fun parse(s: String) = s.replace(',', '.').toFloatOrNull()
    HacimSheet(onDismiss) {
        Text("Ölçüm ekle", style = HacimType.h2, color = HacimTheme.colors.textPrimary)
        HacimTextField(weight, { weight = it }, "Kilo (kg)", placeholder = "72,0", leadingIcon = HacimIcons.Target, keyboardType = KeyboardType.Decimal)
        HacimTextField(waist, { waist = it }, "Bel (cm) · isteğe bağlı", leadingIcon = HacimIcons.Edit, keyboardType = KeyboardType.Decimal)
        HacimTextField(arm, { arm = it }, "Kol (cm) · isteğe bağlı", leadingIcon = HacimIcons.Edit, keyboardType = KeyboardType.Decimal)
        HacimButton(
            "Kaydet", { onSave(parse(weight), parse(waist), parse(arm)) }, Modifier.fillMaxWidth(),
            enabled = listOf(weight, waist, arm).any { parse(it) != null }, loading = saving,
        )
    }
}
