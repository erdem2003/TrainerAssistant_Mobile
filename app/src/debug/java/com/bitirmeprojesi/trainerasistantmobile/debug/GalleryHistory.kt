package com.bitirmeprojesi.trainerasistantmobile.debug

import androidx.compose.runtime.Composable
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RepDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SetDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutDetailContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutHistoryContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.ShareCardContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.ShareCardData
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private val HIST_TODAY = LocalDate.of(2026, 9, 26)

private fun at(day: Int, hour: Int, min: Int = 0) =
    LocalDateTime.of(2026, 9, day, hour, min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun summary(id: String, ex: String, day: Int, reps: Int, clean: Int) =
    WorkoutSummaryDto(id, ex, at(day, 19), at(day, 19, 8), 3, reps, (reps * (100 - clean) / 100f).toInt())

private val HISTORY = listOf(
    summary("1", "squat", 26, 62, 91), summary("2", "push_up", 26, 45, 94), summary("3", "sit_up", 25, 40, 88),
    summary("4", "squat", 23, 58, 86), summary("5", "push_up", 19, 40, 90), summary("6", "bench_press", 18, 32, 78),
)

private fun set(i: Int, n: Int, errs: Map<Int, String>) = SetDetailDto(
    i, at(26, 19, 4), at(26, 19, 6), n,
    (1..n).map { r -> RepDetailDto(r, 2f, 1f, 1f, 1f, listOfNotNull(errs[r])) },
)

private val DETAIL = WorkoutDetailDto(
    "1", "squat", at(26, 19, 4), at(26, 19, 4) + (8 * 60 + 15) * 1000L, 3, 62,
    listOf(set(1, 20, emptyMap()), set(2, 20, mapOf(7 to "HEEL_LIFT", 14 to "HEEL_LIFT")), set(3, 22, mapOf(4 to "INSUFFICIENT_DEPTH", 12 to "INSUFFICIENT_DEPTH", 18 to "INSUFFICIENT_DEPTH"))),
)

/** `08 — Antrenman / Geçmiş` */
internal val HISTORY_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "history_list" to { WorkoutHistoryContent(HISTORY, false, null, {}, {}, {}, {}, today = HIST_TODAY) },           // 42:254
    "history_empty" to { WorkoutHistoryContent(emptyList(), false, null, {}, {}, {}, {}, today = HIST_TODAY) },      // 42:406
    "history_loading" to { WorkoutHistoryContent(emptyList(), true, null, {}, {}, {}, {}, today = HIST_TODAY) },     // 42:449
    "history_detail" to {                                                                                              // 42:495
        WorkoutDetailContent(DETAIL, summary("4", "squat", 23, 58, 88), false, null, false, false, null, {}, {}, {})
    },
)

/** `42:631` — detay ekranının üstünde %45 scrim + kart (diyalog yerine aynı düzen, ekran görüntüsü için). */
internal val HISTORY_SHARE_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "history_share" to {
        Box(Modifier.fillMaxSize()) {
            WorkoutDetailContent(DETAIL, summary("4", "squat", 23, 58, 88), false, null, false, false, null, {}, {}, {})
            Box(Modifier.fillMaxSize().background(Color(0x7315131F)), contentAlignment = Alignment.Center) {
                ShareCardContent(ShareCardData.from(DETAIL), {}, onShareToFeed = {}, sharing = false)
            }
        }
    },
)
