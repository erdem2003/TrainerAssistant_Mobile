package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

enum class CueKind { Form, Setup }

/**
 * Figma `SessionCue` (24:435): oturum modunun TEK mesajı. Form = mercan, kurulum = kobalt.
 * Kamera üstünde düz renk; blur/gölge yok (design-system §1, kontrast ≥ 7:1).
 * Her zaman sesle aynı anda gösterilir — sesi tetikleyen FeedbackEngine, burası yalnız çizer.
 */
@Composable
fun SessionCue(text: String, kind: CueKind, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.x2xl))
            .background(if (kind == CueKind.Form) c.sessionCue else c.bgBrand)
            .padding(HacimSpacing.xl),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Icon(if (kind == CueKind.Form) HacimIcons.Voice else HacimIcons.Target, null, Modifier.size(24.dp), tint = c.sessionText)
        Text(text, style = HacimType.h2, color = c.sessionText, modifier = Modifier.weight(1f))
    }
}
