package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import android.content.ContentValues
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.bitirmeprojesi.trainerasistant.core.health.ExerciseEnergy
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val CARD_BG = NabizColors.Accent
private val CARD_TEXT = NabizColors.Background
private val SHEET_BG = NabizColors.Card

private val EXERCISE_LABELS = mapOf(
    WorkoutRecord.PUSH_UP to "ŞINAV",
    "sit_up" to "MEKİK",
    "squat" to "SQUAT",
)

/**
 * A4 — paylaşılabilir antrenman kartı.
 *
 * ★ KARTTA YALNIZCA SAYI VAR ★
 * Görüntü, video ve landmark verisi karta hiç girmiyor — ADR 0002'nin "görüntü
 * cihazdan çıkmaz" ilkesiyle aynı doğrultuda: sunucuya giden zaten yalnızca
 * türetilmiş sayılardı, burada da öyle. Kart TAMAMEN cihazda çiziliyor;
 * sunucu tarafı bu özellik için hiç değişmedi.
 */
@Composable
fun ShareCardDialog(
    record: WorkoutRecord,
    weightKg: Float?,
    isPersonalRecord: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    var busy by remember { mutableStateOf(false) }

    val activeSeconds = record.sets.fold(0f) { acc, set -> acc + set.durationSeconds }
    val kcal = HealthMetrics.estimatedCalories(
        weightKg = weightKg,
        activeSeconds = activeSeconds,
        met = ExerciseEnergy.metFor(record.exerciseId),
    )
    val cleanReps = record.totalReps - record.sets.sumOf { it.repsWithErrors }
    val cleanPct = if (record.totalReps > 0) (cleanReps * 100 / record.totalReps) else 0
    val bestSet = record.sets.maxOfOrNull { it.repCount } ?: 0
    val minutes = (activeSeconds / 60f).let { if (it < 1f) "%.0f sn".format(activeSeconds) else "%.0f dk".format(it) }

    fun capture(onReady: (android.graphics.Bitmap) -> Unit) {
        scope.launch {
            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
            onReady(bitmap)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(SHEET_BG)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Antrenman bitti",
                color = Color.White,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
            )
            Spacer(Modifier.height(20.dp))

            // Bu Box GRAPHICSLAYER'a kaydediliyor — paylaşılan/kaydedilen PNG
            // yalnızca bu içeriği görür, diyalogun geri kalanını değil.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .drawWithContent {
                        graphicsLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(graphicsLayer)
                    }
                    .background(CARD_BG)
                    .padding(24.dp),
            ) {
                Text(
                    EXERCISE_LABELS[record.exerciseId] ?: record.exerciseId.uppercase(),
                    color = CARD_TEXT.copy(alpha = 0.55f),
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text(
                    "${record.totalReps}",
                    color = CARD_TEXT,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 56.sp,
                )
                Text(
                    "tekrar",
                    color = CARD_TEXT.copy(alpha = 0.6f),
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(CARD_TEXT.copy(alpha = 0.15f)))
                Spacer(Modifier.height(14.dp))

                listOf(
                    "Temiz tekrar" to "%$cleanPct",
                    "Süre" to minutes,
                    "Kalori" to (kcal?.let { "~${it.toInt()} kcal" } ?: "—"),
                    "En iyi set" to "$bestSet tekrar",
                ).forEach { (label, value) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    ) {
                        Text(label, color = CARD_TEXT.copy(alpha = 0.6f), fontFamily = NabizBody, fontSize = 13.sp)
                        Text(value, color = CARD_TEXT, fontFamily = NabizBody, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("AI Fitness Coach", color = CARD_TEXT.copy(alpha = 0.45f), fontFamily = NabizBody, fontSize = 11.sp)
                    if (isPersonalRecord) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(CARD_TEXT).padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("YENİ REKOR", color = CARD_BG, fontFamily = NabizBody, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                ShareActionButton(
                    text = if (busy) "…" else "Paylaş",
                    background = CARD_BG,
                    textColor = CARD_TEXT,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) {
                    busy = true
                    capture { bitmap ->
                        scope.launch(Dispatchers.IO) {
                            val uri = saveToCache(context, bitmap)
                            withContext(Dispatchers.Main) {
                                busy = false
                                if (uri != null) shareImage(context, uri)
                            }
                        }
                    }
                }
                ShareActionButton(
                    text = if (busy) "…" else "Galeriye kaydet",
                    background = Color(0xFF494358),
                    textColor = Color.White,
                    modifier = Modifier.weight(1f),
                    enabled = !busy,
                ) {
                    busy = true
                    capture { bitmap ->
                        scope.launch(Dispatchers.IO) {
                            val saved = saveToGallery(context, bitmap)
                            withContext(Dispatchers.Main) {
                                busy = false
                                Toast.makeText(
                                    context,
                                    if (saved) "Galeriye kaydedildi" else "Kaydedilemedi",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareActionButton(
    text: String,
    background: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = textColor, fontFamily = NabizDisplay, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

private fun saveToCache(context: android.content.Context, bitmap: android.graphics.Bitmap): android.net.Uri? = try {
    val dir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(dir, "workout_card_${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
} catch (_: Exception) {
    null
}

private fun shareImage(context: android.content.Context, uri: android.net.Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun saveToGallery(context: android.content.Context, bitmap: android.graphics.Bitmap): Boolean = try {
    val name = "trainer_${System.currentTimeMillis()}.png"
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/AI Fitness Coach")
        }
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    uri?.let { target ->
        resolver.openOutputStream(target)?.use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    uri != null
} catch (_: Exception) {
    false
}
