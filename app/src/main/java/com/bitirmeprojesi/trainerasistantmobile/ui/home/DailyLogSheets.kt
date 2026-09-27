package com.bitirmeprojesi.trainerasistantmobile.ui.home

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/** Figma su hedefi — sunucuda kişisel bir su hedefi alanı yok; genel öneri. */
const val WATER_GOAL_ML = 2500

/** "1,2" — litre, tek ya da iki ondalık, Türkçe virgül. */
fun litres(ml: Int): String {
    val l = ml / 1000f
    val s = if (ml % 100 == 0) "%.1f".format(java.util.Locale.US, l) else "%.2f".format(java.util.Locale.US, l)
    return s.trimEnd('0').trimEnd('.').replace('.', ',').ifEmpty { "0" }
}

/** "6 sa 40 dk" */
fun sleepLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (m == 0) "$h sa" else "$h sa $m dk"
}

/** Figma `Bugün / Su sheet` (30:575). */
@Composable
fun WaterSheet(currentMl: Int, saving: Boolean, onSave: (Int) -> Unit, onReset: () -> Unit, onDismiss: () -> Unit) {
    val c = HacimTheme.colors
    var amount by remember { mutableIntStateOf(250) }
    HacimSheet(onDismiss) {
        Text("Bugünkü su", style = HacimType.h2, color = c.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            // Seçilen miktar eklenmiş hâli gösteriliyor: "Kaydet"e basınca ne olacağı önceden görünsün.
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(litres(currentMl + amount), style = HacimType.displayL, color = c.textPrimary)
                Text("/ ${litres(WATER_GOAL_ML)} L", style = HacimType.bodyL, color = c.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                listOf(150, 250, 500).forEach { ml ->
                    HacimChip("+$ml ml", selected = amount == ml, onClick = { amount = ml }, modifier = Modifier.weight(1f))
                }
            }
            HacimButton("Kaydet", { onSave(amount) }, Modifier.fillMaxWidth(), loading = saving)
            if (currentMl > 0) {
                HacimButton("Bugünü sıfırla", onReset, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, enabled = !saving)
            }
        }
    }
}

/** Figma `Bugün / Uyku sheet` (30:605). Süre yatış–kalkış saatlerinden hesaplanır. */
@Composable
fun SleepSheet(currentMinutes: Int?, weekAverage: Int?, saving: Boolean, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    val c = HacimTheme.colors
    val context = LocalContext.current
    // Kalkış 07:00 varsayılır; mevcut kayıt varsa yatış ondan geri hesaplanır.
    var wake by remember { mutableIntStateOf(7 * 60) }
    var bed by remember { mutableIntStateOf(((7 * 60 - (currentMinutes ?: 8 * 60)) % 1440 + 1440) % 1440) }
    val duration = ((wake - bed) % 1440 + 1440) % 1440
    fun pick(initial: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, initial / 60, initial % 60, true).show()
    }
    HacimSheet(onDismiss) {
        Text("Dün gece uyku", style = HacimType.h2, color = c.textPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                TimeBox("Yattım", bed, Modifier.weight(1f)) { pick(bed) { bed = it } }
                TimeBox("Kalktım", wake, Modifier.weight(1f)) { pick(wake) { wake = it } }
            }
            Text(
                buildString {
                    append(sleepLabel(duration)).append(" · hedefin 7–8 sa")
                    weekAverage?.let { append(" · son 7 gün ort. ").append(sleepLabel(it)) }
                },
                style = HacimType.caption, color = c.textSecondary,
            )
            HacimButton("Kaydet", { onSave(duration) }, Modifier.fillMaxWidth(), loading = saving, enabled = duration > 0)
        }
    }
}

@Composable
private fun TimeBox(label: String, minutes: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Column(
        modifier.clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSurfaceMuted).clickable(onClick = onClick).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
    ) {
        Text(label, style = HacimType.caption, color = c.textSecondary)
        Text("%02d:%02d".format(minutes / 60, minutes % 60), style = HacimType.h1, color = c.textPrimary)
    }
}
