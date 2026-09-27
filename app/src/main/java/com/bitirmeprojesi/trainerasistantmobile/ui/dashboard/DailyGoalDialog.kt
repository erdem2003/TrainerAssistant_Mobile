package com.bitirmeprojesi.trainerasistantmobile.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Günlük tekrar hedefi — Figma `Bugün / Günlük hedef sheet` (30:542).
 *
 * Adı geriye uyumluluk için "Dialog" kaldı; artık bir alt sayfa. Kaydetme sınırı
 * `DashboardViewModel.setDailyGoal`'de ([MIN]–[MAX]); burada da aynı aralıkta tutuluyor.
 * Figma'daki "hedefine göre önerilen 60–90" satırı yok: öneriyi dayandıracağımız
 * bir kural tanımlı değil, uydurulmuş bir aralık göstermiyoruz.
 */
@Composable
fun DailyGoalDialog(
    current: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = HacimTheme.colors
    var value by remember { mutableIntStateOf(current.coerceIn(MIN, MAX)) }
    HacimSheet(onDismiss) {
        Text("Günlük tekrar hedefi", style = HacimType.h2, color = c.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(HacimSpacing.x2xl, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                HacimIconButton(HacimIcons.Minus, "Azalt", { value = (value - STEP).coerceAtLeast(MIN) }, size = 48.dp)
                Text("$value", style = HacimType.displayL, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 104.dp))
                HacimIconButton(HacimIcons.Plus, "Artır", { value = (value + STEP).coerceAtMost(MAX) }, size = 48.dp)
            }
            Text("tekrar / gün", style = HacimType.caption, color = c.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            HacimButton("Kaydet", { onConfirm(value) }, Modifier.fillMaxWidth())
        }
    }
}

private const val MIN = 1
private const val MAX = 1000
private const val STEP = 5
