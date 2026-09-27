package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val MAX_PHOTO_BYTES = 5 * 1024 * 1024

/** Sunucunun gönderi notu sınırı (`schemas.py` `note: max_length=500`). */
private const val MAX_NOTE = 500

/** Seçilen fotoğraf: baytlar yalnızca sınırın altındaysa tutulur, üstündeyse yalnız boyut. */
internal data class ComposerPhoto(val bytes: ByteArray?, val contentType: String?, val sizeBytes: Int) {
    val tooLarge: Boolean get() = sizeBytes > MAX_PHOTO_BYTES
}

/**
 * Motivasyon gönderisi (ADR 0016) — Figma `Sosyal / Motivasyon gönderisi` (45:648)
 * ve fotoğraf çok büyük (45:689). Serbest metin + opsiyonel TEK fotoğraf;
 * antrenmana bağlı değil, sunucuya varınca VISIBLE olur.
 */
@Composable
fun MotivationComposerScreen(
    posting: Boolean,
    error: String?,
    myName: String,
    onSubmit: (note: String, photoBytes: ByteArray?, photoContentType: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<ComposerPhoto?>(null) }
    var loadingPhoto by remember { mutableStateOf(false) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        loadingPhoto = true
        scope.launch {
            photo = withContext(Dispatchers.IO) {
                runCatching {
                    val type = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                    ComposerPhoto(bytes.takeIf { it.size <= MAX_PHOTO_BYTES }, type, bytes.size)
                }.getOrNull()
            }
            loadingPhoto = false
        }
    }
    HacimFullScreenDialog({ if (!posting) onDismiss() }, lightBars = true) {
        MotivationComposerContent(
            myName, posting, error, photo, loadingPhoto,
            onPickPhoto = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemovePhoto = { photo = null },
            onSubmit = { note -> onSubmit(note, photo?.bytes, photo?.contentType) },
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun MotivationComposerContent(
    myName: String,
    posting: Boolean,
    error: String?,
    photo: ComposerPhoto?,
    loadingPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialNote: String = "",
) {
    val c = HacimTheme.colors
    var note by remember { mutableStateOf(initialNote) }
    val canSubmit = !posting && photo?.tooLarge != true && (note.isNotBlank() || photo?.bytes != null)
    Column(modifier.fillMaxSize().background(c.bgCanvas).systemBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HacimIconButton(HacimIcons.Close, "Kapat", onDismiss, size = 48.dp)
            Text("Motivasyon", style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            HacimButton("Paylaş", { onSubmit(note.trim()) }, size = HacimButtonSize.M, enabled = canSubmit, loading = posting)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                HacimAvatar(initialsOf(myName))
                BasicTextField(
                    note, { note = it.take(MAX_NOTE) },
                    textStyle = HacimType.bodyL.copy(color = c.textPrimary),
                    cursorBrush = SolidColor(c.textBrand),
                    modifier = Modifier.weight(1f).padding(top = 8.dp),
                    decorationBox = { inner ->
                        if (note.isEmpty()) Text("Bugün seni ne motive etti?", style = HacimType.bodyL, color = c.textDisabled)
                        inner()
                    },
                )
            }
            if (photo != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(HacimRadius.x3xl))
                        .background(Brush.linearGradient(listOf(Color(0xFFDDE2FF), Color(0xFF7F8CFF))))
                        .then(if (photo.tooLarge) Modifier.border(2.dp, c.borderError, RoundedCornerShape(HacimRadius.x3xl)) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    val bytes = photo.bytes
                    if (bytes != null) {
                        val bitmap = remember(bytes) {
                            android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes)))
                        }
                        Image(bitmap.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(HacimIcons.Photo, null, Modifier.size(32.dp), tint = Color.White)
                    }
                    HacimIconButton(HacimIcons.Close, "Fotoğrafı kaldır", onRemovePhoto, Modifier.align(Alignment.TopEnd).padding(12.dp), size = 40.dp)
                }
                if (photo.tooLarge) {
                    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                        Icon(HacimIcons.Alert, null, Modifier.size(20.dp), tint = c.textError)
                        Text(
                            "Fotoğraf 5 MB’tan büyük (${String.format(Locale("tr"), "%.1f", photo.sizeBytes / 1_048_576f)} MB). Daha küçük bir fotoğraf seç.",
                            style = HacimType.bodyM, color = c.textError,
                        )
                    }
                }
            }
            if (error != null) Text(error, style = HacimType.bodyM, color = c.textError)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HacimIconButton(HacimIcons.Photo, "Fotoğraf ekle", { if (!loadingPhoto) onPickPhoto() }, size = 48.dp)
            Spacer(Modifier.weight(1f))
            Text("${note.length} / $MAX_NOTE", style = HacimType.caption, color = c.textSecondary)
        }
        Text(
            "Herkese açık · akışta tüm kullanıcılar görür. JPEG/PNG/WEBP, en fazla 5 MB.",
            style = HacimType.caption, color = c.textSecondary,
            modifier = Modifier.padding(horizontal = HacimSpacing.screen).padding(bottom = HacimSpacing.lg),
        )
    }
}
