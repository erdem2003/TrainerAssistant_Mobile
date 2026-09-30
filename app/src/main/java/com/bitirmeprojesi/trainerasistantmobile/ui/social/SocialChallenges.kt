package com.bitirmeprojesi.trainerasistantmobile.ui.social

import com.bitirmeprojesi.trainerasistantmobile.ads.nativeAdItem
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Challenge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBadge
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimEmptyState
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSkeleton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTone
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/**
 * Meydan okumalar — Figma `Sosyal / Meydan okumalar` (46:1007).
 *
 * İlerleme saklanmıyor, her sorguda antrenmanlardan hesaplanıyor (ADR 0012).
 * Liste yalnızca katıldığın meydan okumaları içerir (sunucu `list_for_user`);
 * Figma'daki "davet et" akışı sunucuda yok, bu yüzden buton yalnız "Oluştur".
 */
@Composable
internal fun ChallengesSection(
    challenges: List<Challenge>,
    loading: Boolean,
    error: String?,
    onCreate: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    when {
        challenges.isEmpty() && loading -> Column(
            modifier.fillMaxSize().padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) { repeat(2) { HacimSkeleton(Modifier.fillMaxWidth().height(150.dp), HacimRadius.xl) } }
        challenges.isEmpty() && error != null -> HacimEmptyState(
            R.drawable.ill3d_cloud_off, "Meydan okumalar alınamadı.", "Bağlantını kontrol edip tekrar dene.",
            modifier, actionLabel = "Tekrar dene", onAction = onRetry,
        )
        challenges.isEmpty() -> HacimEmptyState(
            R.drawable.ill3d_trophy, "Henüz meydan okuma yok.", "Bir hedef koy ve süresi içinde tamamla.",
            modifier, actionLabel = "Yeni meydan okuma", onAction = onCreate,
        )
        else -> LazyColumn(
            modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.xs, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            item { HacimButton("Yeni meydan okuma", onCreate, Modifier.fillMaxWidth(), icon = HacimIcons.Plus) }
            items(challenges, key = { it.id }) { ChallengeCard(it, now) }
            nativeAdItem("challenges")
        }
    }
}

@Composable
private fun ChallengeCard(ch: Challenge, now: Long) {
    val c = HacimTheme.colors
    val ended = now >= ch.endsAtEpochMs
    val daysLeft = ((ch.endsAtEpochMs - now) / 86_400_000L).toInt().coerceAtLeast(0)
    val ordered = ch.participants.sortedWith(compareByDescending<com.bitirmeprojesi.trainerasistantmobile.data.repository.ChallengeParticipant> { it.isMe }.thenByDescending { it.progressReps })
    fun nameOf(p: com.bitirmeprojesi.trainerasistantmobile.data.repository.ChallengeParticipant) =
        if (p.isMe) "Sen" else p.displayName?.substringBefore(' ') ?: "Silinmiş"
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.bgSurface).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ch.title, style = HacimType.h3, color = c.textPrimary, modifier = Modifier.weight(1f))
            if (ended) HacimBadge("Bitti", HacimTone.Success)
            else HacimBadge(if (daysLeft == 0) "bugün bitiyor" else "$daysLeft gün kaldı", HacimTone.Reward)
        }
        Text(ordered.joinToString(", ") { nameOf(it) }, style = HacimType.caption, color = c.textSecondary)
        ordered.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                Text(nameOf(p), style = HacimType.caption, color = c.textPrimary, modifier = Modifier.width(44.dp), maxLines = 1)
                Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.borderDefault)) {
                    Box(
                        Modifier
                            .fillMaxWidth((p.progressReps.toFloat() / ch.targetReps.coerceAtLeast(1)).coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (p.isMe) c.bgBrand else c.bgBrandSubtle),
                    )
                }
                Text("${p.progressReps}", style = HacimType.caption, color = c.textSecondary)
            }
        }
        val me = ch.participants.firstOrNull { it.isMe }
        if (ended && me != null && me.progressReps >= ch.targetReps) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                Image(painterResource(R.drawable.ill3d_trophy), null, Modifier.size(44.dp))
                Text("Kazandın! ${me.progressReps}/${ch.targetReps}", style = HacimType.bodyMStrong, color = c.textReward)
            }
        }
    }
}

/** Figma `Sosyal / Meydan okuma oluştur` (46:1119). `exerciseId=null` = tüm egzersizler. */
@Composable
internal fun CreateChallengeSheet(
    creating: Boolean,
    onCreate: (title: String, exerciseId: String?, targetReps: Int, days: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    HacimSheet(onDismiss) { CreateChallengeForm(creating, onCreate) }
}

@Composable
internal fun CreateChallengeForm(
    creating: Boolean,
    onCreate: (title: String, exerciseId: String?, targetReps: Int, days: Int) -> Unit,
) {
    val c = HacimTheme.colors
    var title by remember { mutableStateOf("") }
    var exercise by remember { mutableStateOf<String?>(WorkoutRecord.PUSH_UP) }
    var target by remember { mutableStateOf("1000") }
    var days by remember { mutableStateOf("30") }
    Text("Yeni meydan okuma", style = HacimType.h2, color = c.textPrimary)
    HacimTextField(title, { title = it.take(100) }, "Başlık", placeholder = "30 günde 1000 şınav", leadingIcon = HacimIcons.Trophy)
    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
        listOf(WorkoutRecord.PUSH_UP to "Şınav", WorkoutRecord.SQUAT to "Squat", WorkoutRecord.SIT_UP to "Mekik", null to "Hepsi").forEach { (id, label) ->
            HacimChip(label, exercise == id, { exercise = id })
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
        NumberBox("Hedef tekrar", target, { target = it }, Modifier.weight(1f))
        NumberBox("Kaç gün", days, { days = it }, Modifier.weight(1f))
    }
    val t = target.toIntOrNull()
    val d = days.toIntOrNull()
    HacimButton(
        "Oluştur", { if (t != null && d != null) onCreate(title.trim(), exercise, t, d) },
        Modifier.fillMaxWidth(), enabled = title.isNotBlank() && (t ?: 0) > 0 && (d ?: 0) in 1..365, loading = creating,
    )
}

@Composable
private fun NumberBox(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    val c = HacimTheme.colors
    Column(modifier.clip(RoundedCornerShape(HacimRadius.lg)).background(c.bgSurfaceMuted).padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md)) {
        Text(label, style = HacimType.caption, color = c.textSecondary)
        BasicTextField(
            value, { onChange(it.filter(Char::isDigit).take(5)) }, singleLine = true,
            textStyle = HacimType.h1.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.textBrand),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
    }
}
