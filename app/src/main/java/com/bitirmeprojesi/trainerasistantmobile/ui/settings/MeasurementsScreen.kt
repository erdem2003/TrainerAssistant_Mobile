package com.bitirmeprojesi.trainerasistantmobile.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

// Nabiz redesign (Figma node 76:76, "Nabız · 28 — Vücut Ölçüleri") ile birebir.
private val BG = NabizColors.Background
private val CARD = NabizColors.Card
private val ACC = NabizColors.Accent

@HiltViewModel
class MeasurementsViewModel @Inject constructor(
    private val repository: FeatureRepository,
) : ViewModel() {

    var entries by mutableStateOf<List<MeasurementDto>>(emptyList())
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
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure -> error = "Ölçüm geçmişi alınamadı."
            }
            loading = false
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

@Composable
fun MeasurementsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeasurementsViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier = modifier.fillMaxSize().background(BG)) {
        when {
            viewModel.loading && viewModel.entries.isEmpty() -> CircularProgressIndicator(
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

            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 78.dp, bottom = 100.dp),
            ) {
                item {
                    Text(
                        "Vücut Ölçüleri",
                        color = NabizColors.OnDark,
                        fontFamily = NabizDisplay,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                }

                if (viewModel.entries.isEmpty()) {
                    item {
                        Text(
                            "Henüz ölçüm eklenmedi. Aşağıdan ilk ölçümünü ekle.",
                            color = NabizColors.Muted,
                            fontFamily = NabizBody,
                            fontSize = 13.sp,
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                } else {
                    val first = viewModel.entries.first()
                    val last = viewModel.entries.last()
                    item {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetricStatTile("KİLO", last.weightKg, "kg", Modifier.weight(1f))
                            MetricStatTile("BEL", last.waistCm, "cm", Modifier.weight(1f))
                            MetricStatTile("KOL", last.armCm, "cm", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))
                        MetricSummaryCard("Kilo", first.weightKg, last.weightKg, "kg")
                        Spacer(Modifier.height(16.dp))
                        MetricSummaryCard("Bel", first.waistCm, last.waistCm, "cm")
                        Spacer(Modifier.height(16.dp))
                        MetricSummaryCard("Kol", first.armCm, last.armCm, "cm")
                        Spacer(Modifier.height(24.dp))
                        Text(
                            "GEÇMİŞ KAYITLAR",
                            color = NabizColors.Muted,
                            fontFamily = NabizBody,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 1.5.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    items(viewModel.entries.reversed()) { entry ->
                        EntryRow(entry)
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }

        BackButton(onClick = onBack, modifier = Modifier.padding(22.dp))

        AddMeasurementSheet(
            saving = viewModel.saving,
            onSave = { w, waist, arm -> viewModel.addMeasurement(w, waist, arm) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Figma "Stat" karti — 107x84, buyuk deger + kucuk etiket. */
@Composable
private fun MetricStatTile(label: String, value: Float?, unit: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .height(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CARD)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            value?.let { "%.1f$unit".format(it) } ?: "—",
            color = NabizColors.OnDark,
            fontFamily = NabizDisplay,
            fontWeight = FontWeight.Black,
            fontSize = 19.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = NabizColors.Muted,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun MetricSummaryCard(label: String, first: Float?, last: Float?, unit: String) {
    if (last == null) return
    val delta = if (first != null) last - first else null

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CARD)
            .padding(20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(label, color = NabizColors.OnDark, fontFamily = NabizBody, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(
                "%.1f $unit".format(last),
                color = ACC,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
            )
        }
        if (delta != null && kotlin.math.abs(delta) > 0.05f) {
            Text(
                "%+.1f".format(delta),
                color = if (delta < 0) NabizColors.Cyan else ACC,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun EntryRow(entry: MeasurementDto) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CARD)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(entry.date, color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 12.sp)
        Text(
            listOfNotNull(
                entry.weightKg?.let { "%.1f kg".format(it) },
                entry.waistCm?.let { "%.0f cm bel".format(it) },
                entry.armCm?.let { "%.1f cm kol".format(it) },
            ).joinToString(" · "),
            color = NabizColors.OnDark,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun AddMeasurementSheet(
    saving: Boolean,
    onSave: (Float?, Float?, Float?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var weight by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }

    Column(
        modifier
            .fillMaxWidth()
            .background(BG)
            .padding(22.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MeasureField("Kilo", weight, { weight = it }, Modifier.weight(1f))
            MeasureField("Bel", waist, { waist = it }, Modifier.weight(1f))
            MeasureField("Kol", arm, { arm = it }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.5.dp, ACC, RoundedCornerShape(14.dp))
                .clickable(enabled = !saving) {
                    onSave(weight.toFloatOrNull(), waist.toFloatOrNull(), arm.toFloatOrNull())
                    weight = ""
                    waist = ""
                    arm = ""
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (saving) "KAYDEDİLİYOR…" else "+ ÖLÇÜM EKLE",
                color = ACC,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
            )
        }
    }
}

@Composable
private fun MeasureField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label, color = NabizColors.Muted, fontFamily = NabizBody, fontSize = 11.sp)
        TextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = androidx.compose.ui.text.TextStyle(color = NabizColors.OnDark, fontSize = 14.sp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = CARD,
                unfocusedContainerColor = CARD,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = ACC,
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        )
    }
}
