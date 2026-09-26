package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.decodeBitmap
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_PHOTO_BYTES = 5 * 1024 * 1024

/**
 * Twitter/X tarzı motivasyon gönderisi (ADR 0016) — serbest metin + opsiyonel
 * TEK fotoğraf. Antrenmana bağlı DEĞİL, sunucuya varış anında VISIBLE olur
 * (`app/routers/posts.py::create_motivation_post`), `PENDING_SNAPSHOT`
 * beklemez (WORKOUT gönderisinin aksine).
 */
@Composable
fun MotivationComposerScreen(
    posting: Boolean,
    error: String?,
    onSubmit: (note: String, photoBytes: ByteArray?, photoContentType: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var note by remember { mutableStateOf("") }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var photoContentType by remember { mutableStateOf<String?>(null) }
    var photoTooLarge by remember { mutableStateOf(false) }
    var loadingPhoto by remember { mutableStateOf(false) }

    val pickPhoto = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        loadingPhoto = true
        photoTooLarge = false
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val type = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    bytes?.let { it to type }
                }.getOrNull()
            }
            if (result != null && result.first.size <= MAX_PHOTO_BYTES) {
                photoBytes = result.first
                photoContentType = result.second
            } else if (result != null) {
                photoTooLarge = true
            }
            loadingPhoto = false
        }
    }

    Dialog(onDismissRequest = { if (!posting) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(NabizColors.Card)
                .padding(20.dp),
        ) {
            Text(
                text = "Motivasyon paylaş",
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Arkadaşların görsün — bir cümle, bir kare, ikisi de olabilir.",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))

            TextField(
                value = note,
                onValueChange = { if (it.length <= 280) note = it },
                placeholder = { Text("Bugün ne yaptın, ne hissediyorsun?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = NabizColors.Background,
                    unfocusedContainerColor = NabizColors.Background,
                    focusedTextColor = NabizColors.OnDark,
                    unfocusedTextColor = NabizColors.OnDark,
                    cursorColor = NabizColors.Accent,
                    focusedIndicatorColor = NabizColors.Accent,
                    unfocusedIndicatorColor = NabizColors.IconInactive,
                ),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${note.length}/280",
                color = NabizColors.Faint,
                fontFamily = NabizBody,
                fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            val currentPhoto = photoBytes
            if (currentPhoto != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    DecodedPhoto(bytes = currentPhoto, modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(14.dp)))
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NabizColors.Background.copy(alpha = 0.7f))
                            .clickable { photoBytes = null; photoContentType = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("✕", color = NabizColors.OnDark, fontSize = 13.sp)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NabizColors.Background)
                        .clickable(enabled = !loadingPhoto) {
                            pickPhoto.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        }
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (loadingPhoto) {
                        CircularProgressIndicator(color = NabizColors.Accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("📷 Fotoğraf ekle", color = NabizColors.Accent, fontFamily = NabizBody, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            if (photoTooLarge) {
                Spacer(Modifier.height(6.dp))
                Text("Fotoğraf çok büyük (en fazla 5 MB).", color = NabizColors.Error, fontFamily = NabizBody, fontSize = 12.sp)
            }
            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(error, color = NabizColors.Error, fontFamily = NabizBody, fontSize = 12.sp)
            }

            Spacer(Modifier.height(18.dp))
            val canSubmit = !posting && (note.isNotBlank() || photoBytes != null)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Vazgeç",
                    color = NabizColors.Muted,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
                        .background(NabizColors.Background)
                        .clickable(enabled = !posting, onClick = onDismiss)
                        .padding(vertical = 14.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    text = if (posting) "…" else "Paylaş",
                    color = NabizColors.Background,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(NabizDimens.ButtonRadius))
                        .background(if (canSubmit) NabizColors.Accent else NabizColors.IconInactive)
                        .clickable(enabled = canSubmit) { onSubmit(note.trim(), photoBytes, photoContentType) }
                        .padding(vertical = 14.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

/** Henüz sunucuya gitmemiş, yerel seçili fotoğrafı önizler — `BitmapFactory`
 * yerine `ImageDecoder` (API 28+ hedefi zaten proje minimumunun üstünde). */
@Composable
private fun DecodedPhoto(bytes: ByteArray, modifier: Modifier = Modifier) {
    val bitmap = remember(bytes) {
        val source = android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))
        source.decodeBitmap { _, _ -> }
    }
    Image(bitmap = bitmap.asImageBitmap(), contentDescription = null, modifier = modifier)
}
