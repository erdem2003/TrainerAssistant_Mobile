package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay

/**
 * Antrenman bitiminde gösterilen paylaşım diyalogu — klip seçeneği DAHİL
 * (ADR 0015, Faz S11).
 *
 * ★ NEDEN `WorkoutDetailScreen`'in DİYALOGUNDAN AYRI ★ Geçmiş bir antrenman
 * açıldığında iskelet klip verisi zaten yok (o ekranın kendi KDoc'u —
 * `RepClip` yalnızca canlı oturum belleğinde yaşıyor, ADR 0009). Klip seçimi
 * ANLAMLI olduğu TEK yer burası: `CameraPreview`'ın `lastSetClips`'i henüz
 * bellekteyken, antrenman bitişinin hemen ardından.
 */
@Composable
fun ShareToFeedWithClipDialog(
    sharing: Boolean,
    availableClips: List<RepClip>,
    onConfirm: (note: String, clip: RepClip?) -> Unit,
    onDismiss: () -> Unit,
) {
    var note by remember { mutableStateOf("") }
    var selectedClip by remember { mutableStateOf(availableClips.firstOrNull()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(NabizColors.Card)
                .padding(22.dp),
        ) {
            Text(
                text = "Arkadaşlarla paylaş",
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Bu antrenman kartı Sosyal sekmesindeki feed'de arkadaşlarına görünür.",
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(16.dp))
            TextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Bir not ekle (opsiyonel)") },
                modifier = Modifier.fillMaxWidth(),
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

            if (availableClips.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "İskelet videosu ekle (ADR 0015 — yalnızca sayısal iskelet, görüntü değil)",
                    color = NabizColors.MutedMore,
                    fontFamily = NabizBody,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    availableClips.forEachIndexed { index, clip ->
                        val selected = clip === selectedClip
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (selected) NabizColors.Accent else NabizColors.Background)
                                .clickable { selectedClip = if (selected) null else clip },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "T${clip.repIndex}",
                                color = if (selected) NabizColors.Background else NabizColors.Muted,
                                fontFamily = NabizBody,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                            )
                        }
                        if (index != availableClips.lastIndex) Spacer(Modifier.width(8.dp))
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            PillButton(
                text = "Paylaş",
                onClick = { onConfirm(note, selectedClip) },
                loading = sharing,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
