package com.bitirmeprojesi.trainerasistantmobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.progress.FormTrendPoint
import com.bitirmeprojesi.trainerasistant.core.progress.PersonalRecords
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPermissionGate
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPreview
import com.bitirmeprojesi.trainerasistantmobile.data.WorkoutRepository
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

private enum class Tab(val labelRes: Int) {
    CAMERA(R.string.nav_camera),
    PROGRESS(R.string.nav_progress),
    HISTORY(R.string.nav_history),
    PROFILE(R.string.nav_profile),
}

/**
 * Uygulamanin dort sekmesi.
 *
 * KAMERA ILK SEKME: uygulamanin varlik sebebi antrenman yapmak, istatistik okumak
 * degil. Acilista gecmis gostermek, kullaniciyi yapmasi gereken seyden bir dokunus
 * uzaklastirirdi.
 *
 * Veri yuklemesi sekme degistiginde YENIDEN yapiliyor: antrenman bittiginde
 * ilerleme ekraninin guncel olmasi gerekiyor ve oturum sayisi kucuk oldugu icin
 * yeniden yuklemek onbellek gecerliligi yonetmekten basit.
 */
@Composable
fun AppScaffold(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { WorkoutRepository(context) }
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(Tab.CAMERA) }

    val sessions by repository.observeSessions().collectAsState(initial = emptyList())
    val profile by repository.observeProfile()
        .collectAsState(initial = com.bitirmeprojesi.trainerasistant.core.health.UserProfile())

    var records by remember { mutableStateOf(emptyList<WorkoutRecord>()) }

    // Sekme degisince ya da yeni oturum yazilinca tazelenir.
    LaunchedEffect(tab, sessions.size) {
        if (tab == Tab.PROGRESS || tab == Tab.PROFILE) {
            records = repository.loadAll()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { entry ->
                    NavigationBarItem(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        icon = {},
                        label = { Text(stringResource(entry.labelRes), fontSize = 12.sp) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.CAMERA -> CameraPermissionGate { CameraPreview() }

                Tab.PROGRESS -> {
                    val activeDays = records.map { epochDayOf(it.startedAtMillis) }
                    ProgressScreen(
                        todayReps = records
                            .filter { epochDayOf(it.startedAtMillis) == today() }
                            .sumOf { it.totalReps },
                        goalReps = profile.dailyGoalReps,
                        streak = ProgressStats.currentStreak(activeDays, today()),
                        records = ProgressStats.personalRecords(records, activeDays),
                        trend = trendFor(records),
                        trendError = TREND_ERROR,
                    )
                }

                Tab.HISTORY -> HistoryScreen(sessions = sessions)

                Tab.PROFILE -> ProfileScreen(
                    profile = profile,
                    totalReps = records.sumOf { it.totalReps },
                    activeSeconds = records
                        .flatMap { it.sets }
                        .sumOf { it.durationSeconds.toDouble() }
                        .toFloat(),
                    onSave = { updated -> scope.launch { repository.saveProfile(updated) } },
                )
            }
        }
    }
}

private fun trendFor(records: List<WorkoutRecord>): List<FormTrendPoint> =
    ProgressStats.formTrend(records, TREND_ERROR) { epochDayOf(it) }

/**
 * Egilimde gosterilen hata.
 *
 * `HIP_SAG` secildi cunku tek EMNIYET hatasi (bel riski) ve duzeltilmesi en cok
 * fark yaratan sey. Ileride kullanici secebilir.
 */
private val TREND_ERROR = FormError.HIP_SAG

/**
 * Epoch gun — YEREL saat dilimine gore.
 *
 * `millis / 86_400_000` UTC gunu verir ve Turkiye'de gece 03:00'te yapilan bir
 * antrenman bir onceki gune yazilir; seri sessizce kirilir. Gun kavrami
 * kullanicinin takvimine ait.
 */
private fun epochDayOf(millis: Long): Long {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = millis
    val offset = calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)
    return (millis + offset) / 86_400_000L
}

private fun today(): Long = epochDayOf(System.currentTimeMillis())

private val defaultZone: TimeZone get() = TimeZone.getDefault()
