package com.bitirmeprojesi.trainerasistantmobile.ui.social

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/** Sosyal sekmesinin bölümleri — Figma `Bölüm seçici` sırasıyla. */
enum class SocialSection(val label: String) {
    FEED("Akış"), FRIENDS("Arkadaş"), LEADERBOARD("Yarış"), CHALLENGES("Meydan"), NOTIFICATIONS("Bildirim"),
}

/** İlk iki kelimenin baş harfi — "Mert Aydın" → "MA", tek kelime → tek harf. */
internal fun initialsOf(displayName: String?): String {
    val words = displayName.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

/** Kısa göreli zaman: "şimdi", "5 dk", "2 sa", "3 g", "4 hf". */
internal fun timeAgo(epochMs: Long, now: Long = System.currentTimeMillis()): String {
    val minutes = ((now - epochMs) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "şimdi"
        minutes < 60 -> "$minutes dk"
        minutes < 60 * 24 -> "${minutes / 60} sa"
        minutes < 60 * 24 * 7 -> "${minutes / (60 * 24)} g"
        else -> "${minutes / (60 * 24 * 7)} hf"
    }
}

/** Figma `Sosyal başlık`: H1 + arama, mesajlar, gönderi oluştur. */
@Composable
internal fun SocialHeader(onSearch: () -> Unit, onMessages: () -> Unit, onCompose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = HacimSpacing.screen, vertical = HacimSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Sosyal", style = HacimType.h1, color = HacimTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            HacimIconButton(HacimIcons.Search, "Kullanıcı ara", onSearch, size = 48.dp)
            HacimIconButton(HacimIcons.Comment, "Mesajlar", onMessages, size = 48.dp)
            HacimIconButton(HacimIcons.Plus, "Gönderi paylaş", onCompose, size = 48.dp, style = HacimIconButtonStyle.Brand)
        }
    }
}

/** Figma `Bölüm seçici`: çip şeridi, okunmamış için nokta. */
@Composable
internal fun SocialSectionChips(selected: SocialSection, onSelect: (SocialSection) -> Unit, dots: Set<SocialSection>) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = HacimSpacing.screen, end = HacimSpacing.screen, bottom = HacimSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
    ) {
        SocialSection.entries.forEach { s ->
            HacimChip(s.label, s == selected, { onSelect(s) }, dot = s in dots && s != selected)
        }
    }
}
