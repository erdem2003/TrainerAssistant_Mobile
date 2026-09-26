package com.bitirmeprojesi.trainerasistantmobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors

/**
 * Baş harflerden üretilen renkli daire — sosyal profillerin avatarı.
 *
 * ★ NEDEN GERÇEK FOTOĞRAF DEĞİL ★ Projede resim yükleme kütüphanesi
 * (Coil/Glide) hiç yok; eklemek ADR 0014'ün "yeni dependency yok" kararına
 * aykırı düşerdi (bkz. ADR, "Fotoğraflı serbest gönderi" reddi — aynı
 * gerekçe). Kullanıcı adı/görünen ad zaten var, deterministik bir avatar
 * üretmek sıfır ek altyapı istiyor.
 *
 * `avatarSeed` sunucudan geliyor (`social_profiles.avatar_seed` — kullanıcı
 * id'si) ve RENK seçimini belirliyor; harfler `displayName`'den. İkisinin
 * ayrı olması bilinçli: iki "Ahmet" farklı renkte görünür.
 */
@Composable
fun InitialsAvatar(
    displayName: String,
    avatarSeed: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val color = colorFor(avatarSeed)
    val initials = initialsOf(displayName)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = NabizColors.Background,
            fontFamily = NabizBody,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.4f).sp,
        )
    }
}

/** İlk iki kelimenin ilk harfi, büyük — "Erdem Kılıç" → "EK". */
private fun initialsOf(displayName: String): String {
    val words = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

/**
 * Seed'in hash'inden sabit bir palet elemanı seçer — AYNI seed HER ZAMAN
 * aynı rengi üretir (deterministik), Kotlin'in `hashCode()` çalışma zamanları
 * arası kararlı olmadığı için `String.hashCode()` yerine karakter toplamı
 * kullanılıyor.
 */
private fun colorFor(seed: String): Color {
    val sum = seed.sumOf { it.code }
    return AVATAR_PALETTE[sum % AVATAR_PALETTE.size]
}

/** Nabız'ın koyu zemininde okunaklı, birbirinden ayırt edilebilir 8 ton. */
private val AVATAR_PALETTE = listOf(
    Color(0xFFC6FF3D), // NabizColors.Accent
    Color(0xFF3DE0FF), // NabizColors.Cyan
    Color(0xFFFF8A80),
    Color(0xFFFFB74D),
    Color(0xFFBA68C8),
    Color(0xFF4DD0E1),
    Color(0xFF81C784),
    Color(0xFFF06292),
)
