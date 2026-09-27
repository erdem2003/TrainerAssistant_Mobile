package com.bitirmeprojesi.trainerasistantmobile.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBottomNav
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTab
import com.bitirmeprojesi.trainerasistantmobile.ui.stats.ProgressContent
import com.bitirmeprojesi.trainerasistantmobile.ui.stats.ProgressUi
import com.bitirmeprojesi.trainerasistantmobile.ui.stats.StatBar
import com.bitirmeprojesi.trainerasistantmobile.ui.stats.StatPeriod
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import java.time.LocalDate
import com.bitirmeprojesi.trainerasistantmobile.ui.states.GeneralErrorContent
import com.bitirmeprojesi.trainerasistantmobile.ui.states.OfflineContent
import com.bitirmeprojesi.trainerasistantmobile.ui.states.SessionExpiredContent

/**
 * Figma sayfası başına galeri haritaları. Her giriş: galeri adı → örnek verili ekran,
 * yorumda karşılık gelen Figma düğümü. [DesignGalleryActivity] hepsinde arar.
 */
internal val GROUP_SCREENS: List<Map<String, @Composable () -> Unit>> by lazy {
    listOf(STATE_SCREENS, PROGRESS_SCREENS, HISTORY_SCREENS, HISTORY_SHARE_SCREENS, POST_SCREENS, SOCIAL_SCREENS, CHAT_SCREENS, SETTINGS_SCREENS)
}

private val none: () -> Unit = {}

/** `13 — Durumlar & İzinler` */
private val STATE_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "state_offline" to { OfflineContent(onStartWorkout = none, onRetry = none) },               // 51:56
    "state_error" to { GeneralErrorContent(onRetry = none, onHome = none) },                    // 51:82
    "state_session_expired" to { SessionExpiredContent(onLogin = none) },                       // 51:108
)

/** Ekran + alt gezinme — kabuktaki yerleşimin aynısı (içerik üstte, nav altta). */
@Composable
internal fun TabGallery(tab: HacimTab, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas)) {
        Box(Modifier.weight(1f)) { content() }
        HacimBottomNav(tab, {}, socialBadge = true)
    }
}

private val PROG_DAY = LocalDate.of(2026, 9, 25)   // Cuma — Figma "22–28 Eyl" haftası

private fun progressSample(period: StatPeriod) = ProgressUi(
    period = period, today = PROG_DAY,
    totalReps = if (period == StatPeriod.MONTH) 486 else 142,
    previousReps = if (period == StatPeriod.MONTH) 422 else 124,
    activeDays = 16,
    bars = listOf(18, 32, 0, 26, 40, 26, 0).mapIndexed { i, r ->
        StatBar(PROG_DAY.minusDays(4L - i), listOf("P", "S", "Ç", "P", "C", "C", "P")[i], r)
    },
    monthReps = mapOf(2 to 10, 3 to 22, 5 to 22, 6 to 10, 7 to 30, 8 to 22, 10 to 12, 11 to 30, 12 to 22, 14 to 12, 15 to 22, 16 to 34, 18 to 22, 19 to 30, 20 to 12, 22 to 22, 23 to 12),
    byExercise = listOf("Squat" to 212, "Şınav" to 168, "Mekik" to 84, "Bench press" to 22),
    cleanPercent = 91, cleanDeltaPoints = 3, streak = 5, bestStreak = 9,
    topError = "Kalça sarkması" to 7,
    sleepText = "7 saatten fazla uyuduğun günlerde temiz oranın %6 daha yüksek. (16 gün.)",
)

/** `09 — İlerleme` */
private val PROGRESS_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "progress_week" to { TabGallery(HacimTab.Progress) { ProgressContent(progressSample(StatPeriod.WEEK), {}, none, none, none, none) } },              // 43:2
    "progress_month" to { TabGallery(HacimTab.Progress) { ProgressContent(progressSample(StatPeriod.MONTH), {}, none, none, none, none) } },            // 43:137
    "progress_empty" to { TabGallery(HacimTab.Progress) { ProgressContent(ProgressUi(StatPeriod.WEEK, PROG_DAY, empty = true), {}, none, none, none, none) } },   // 43:259
    "progress_errors" to {                                                                                    // 43:410
        com.bitirmeprojesi.trainerasistantmobile.ui.stats.ErrorDistributionContent(
            com.bitirmeprojesi.trainerasistantmobile.ui.stats.ErrorDistributionUi(
                "push_up", totalReps = 318, repsWithErrors = 29,
                errors = listOf("HIP_SAG" to 14, "INSUFFICIENT_DEPTH" to 8, "TOO_FAST" to 5, "HIP_PIKE" to 2),
            ), {}, none, none,
        )
    },
    "progress_badges" to { com.bitirmeprojesi.trainerasistantmobile.ui.stats.BadgesContent(sampleBadges(), false, false, none, none) },  // 43:479
    "progress_badge_detail" to { com.bitirmeprojesi.trainerasistantmobile.ui.stats.BadgesContent(sampleBadges(), false, false, none, none, initiallyOpen = "streak_7") }, // 43:601
    "progress_loading" to { TabGallery(HacimTab.Progress) { ProgressContent(ProgressUi(StatPeriod.WEEK, PROG_DAY, loading = true), {}, none, none, none, none) } }, // 43:339
)

private fun sampleBadges() = listOf(
    Triple("streak_7", true, 1f), Triple("reps_100", true, 1f), Triple("early_bird", true, 1f),
    Triple("clean_90", true, 1f), Triple("first_squat", true, 1f), Triple("reps_500", true, 1f),
    Triple("streak_30", false, 0.4f), Triple("clean_95", false, 0.9f), Triple("night_owl", false, 0f),
).map { (id, u, p) -> com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.BadgeDto(id, "", id, u, p) }
