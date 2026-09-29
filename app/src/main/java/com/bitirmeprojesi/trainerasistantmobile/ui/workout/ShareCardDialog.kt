package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import android.content.ContentValues
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutDetailDto
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

/** Kartta gosterilen sayilar — canli antrenmandan da gecmisten de ayni kart. */
data class ShareCardData(
    val exerciseId: String,
    val totalReps: Int,
    val cleanPct: Int?,
    val sets: Int,
    val seconds: Long?,
    val formScore: Int? = null,
) {
    companion object {
        fun from(record: WorkoutRecord): ShareCardData {
            val errors = record.sets.sumOf { it.repsWithErrors }
            return ShareCardData(
                record.exerciseId, record.totalReps,
                if (record.totalReps > 0) ((record.totalReps - errors) * 100f / record.totalReps).roundToInt() else null,
                record.totalSets,
                record.sets.fold(0f) { acc, s -> acc + s.durationSeconds }.roundToInt().toLong(),
                com.bitirmeprojesi.trainerasistant.core.workout.FormScore.of(record),
            )
        }

        fun from(detail: WorkoutDetailDto): ShareCardData {
            val reps = detail.sets.flatMap { it.reps }
            return ShareCardData(
                detail.exerciseId, detail.totalReps,
                if (reps.isEmpty()) null else (reps.count { it.formErrors.isEmpty() } * 100f / reps.size).roundToInt(),
                detail.totalSets,
                detail.endedAt?.let { ((it - detail.startedAt) / 1000).coerceAtLeast(0) },
                detail.formScore,
            )
        }
    }
}

/**
 * Paylasilabilir antrenman karti — Figma `Gecmis / Paylasim karti` (42:631).
 *
 * ★ KARTTA YALNIZCA SAYI VAR ★
 * Goruntu, video ve landmark verisi karta hic girmiyor (ADR 0002). Kart TAMAMEN
 * cihazda ciziliyor; "Gorsel olarak kaydet" PNG'yi galeriye yaziyor.
 *
 * [onShareToFeed] `null` ise (antrenman ozeti — akisa paylasim zaten orada bir
 * anahtar) birincil eylem PNG'yi sistem paylasim menusune gonderir.
 */
@Composable
fun ShareCardDialog(
    data: ShareCardData,
    onDismiss: () -> Unit,
    onShareToFeed: ((note: String) -> Unit)? = null,
    sharing: Boolean = false,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ShareCardContent(data, onDismiss, onShareToFeed, sharing)
    }
}

@Composable
internal fun ShareCardContent(
    data: ShareCardData,
    onDismiss: () -> Unit,
    onShareToFeed: ((note: String) -> Unit)?,
    sharing: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    // Yakalama sirasinda bos notun yer tutucusu PNG'ye girmesin.
    var capturing by remember { mutableStateOf(false) }

    fun capture(onReady: suspend (android.graphics.Bitmap) -> Unit) {
        busy = true
        scope.launch {
            capturing = true
            withFrameNanos { }
            withFrameNanos { }
            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
            capturing = false
            onReady(bitmap)
            busy = false
        }
    }

    Column(
        modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box {
            // Bu Column GRAPHICSLAYER'a kaydediliyor — PNG yalnizca karti gorur.
            Column(
                Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        graphicsLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(graphicsLayer)
                    }
                    .clip(RoundedCornerShape(HacimRadius.x3xl))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF4A5CFF), Color(0xFF2133E0))))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val onBrand = HacimTheme.colors.textOnBrand
                Text("nabız", style = HacimType.h3, color = onBrand)
                Text(
                    "${data.totalReps} ${exerciseLabel(data.exerciseId).lowercase(Locale("tr"))}",
                    style = HacimType.displayL.copy(fontSize = HacimType.displayL.fontSize * (40f / 56f), lineHeight = HacimType.displayL.lineHeight * (46f / 60f)),
                    color = onBrand,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    data.formScore?.let { CardStat("$it", "form puanı") }
                    CardStat(data.cleanPct?.let { "%$it" } ?: "—", "temiz")
                    CardStat("${data.sets}", "set")
                    CardStat(data.seconds?.let { "%d:%02d".format(it / 60, it % 60) } ?: "—", "süre")
                }
                BasicTextField(
                    note, { note = it.take(NOTE_MAX) },
                    textStyle = HacimType.bodyM.copy(color = onBrand),
                    cursorBrush = SolidColor(onBrand),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (note.isEmpty() && !capturing) {
                                Text("Bir not ekle (opsiyonel)", style = HacimType.bodyM, color = onBrand.copy(alpha = 0.7f))
                            }
                            inner()
                        }
                    },
                )
            }
            Image(
                painterResource(R.drawable.ill3d_dumbbell), null,
                Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = (-30).dp).size(120.dp).rotate(12f),
            )
        }
        if (onShareToFeed != null) {
            HacimButton(
                "Sosyal akışa paylaş", { onShareToFeed(note) }, Modifier.fillMaxWidth(),
                style = HacimButtonStyle.Reward, icon = HacimIcons.Share, loading = sharing, enabled = !busy,
            )
        } else {
            HacimButton(
                "Paylaş", {
                    capture { bitmap ->
                        val uri = withContext(Dispatchers.IO) { saveToCache(context, bitmap) }
                        if (uri != null) shareImage(context, uri)
                    }
                },
                Modifier.fillMaxWidth(), style = HacimButtonStyle.Reward, icon = HacimIcons.Share, loading = busy,
            )
        }
        HacimButton(
            "Görsel olarak kaydet", {
                capture { bitmap ->
                    val saved = withContext(Dispatchers.IO) { saveToGallery(context, bitmap) }
                    Toast.makeText(context, if (saved) "Galeriye kaydedildi" else "Kaydedilemedi", Toast.LENGTH_SHORT).show()
                }
            },
            Modifier.fillMaxWidth(), style = HacimButtonStyle.Secondary, icon = HacimIcons.Photo, enabled = !busy && !sharing,
        )
        HacimButton("Vazgeç", onDismiss, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost)
    }
}

@Composable
private fun CardStat(value: String, label: String) {
    val onBrand = HacimTheme.colors.textOnBrand
    Column {
        Text(value, style = HacimType.numericM, color = onBrand)
        Text(label, style = HacimType.caption, color = onBrand.copy(alpha = 0.8f))
    }
}

private const val NOTE_MAX = 280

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
    val name = "nabiz_${System.currentTimeMillis()}.png"
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/nabız")
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    uri?.let { target ->
        resolver.openOutputStream(target)?.use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    uri != null
} catch (_: Exception) {
    false
}
