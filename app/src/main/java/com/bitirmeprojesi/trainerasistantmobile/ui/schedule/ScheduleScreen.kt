package com.bitirmeprojesi.trainerasistantmobile.ui.schedule

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDayMark
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * Schedule sekmesi — gun gun program ve gerceklesen.
 *
 * ★ TEK ACIK TEMALI EKRAN ★
 * Uygulamanin geri kalani koyu ([FigmaColors.Background] = #262135) ama referans
 * tasarim burada bilincli bir kirilma yapiyor: ustte koyu baslik + gun seridi,
 * altta beyaz yuvarlak panel. Kullanici bu gorunumu sectigi icin oldugu gibi
 * uygulaniyor. Panelin renkleri [ScheduleColors] altinda YEREL tutuluyor —
 * `FigmaColors`'a eklemek, koyu palete ait olmayan degerleri oraya sizdirirdi.
 *
 * ★ GUNU TAMAMLANMA ISARETI ★
 * Serit uzerindeki dolgu "o gun program TAMAMLANDI" demek, "o gun antrenman
 * yapildi" demek degil. Ikisi farkli: hedefin altinda kalan bir gun antrenman
 * gormus ama tamamlanmamistir ve seritte bunu basari gibi gostermek yanlis olurdu.
 */
@Composable
fun ScheduleScreen(
    dashboard: DashboardViewModel,
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val today = remember { LocalDate.now() }

    // Sekmeye her girişte yeniden okunuyor. [ScheduleViewModel] kendi program
    // kopyasini tutuyor ve Anasayfa'da yapilan degisikligi bilmiyor; yalnizca
    // `init`'te okumak, hedefi 30'a cikardiktan sonra burada 20 gostermek demekti.
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background),
    ) {
        // --- Koyu baslik ---
        Column(Modifier.padding(horizontal = FigmaDimens.ScreenPadding)) {
            Spacer(Modifier.height(26.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        // "BUGÜN" YALNIZCA GERCEKTEN BUGUNSE. Referans tasarimda
                        // sabit "TODAY IS" yaziyor ama orada gun secimi yok; burada
                        // gecmis bir gune bakarken "BUGÜN / 16 Ağustos" yazmak
                        // duz yanlis bilgi olurdu.
                        text = if (viewModel.selected == today) {
                            stringResource(R.string.schedule_today_is)
                        } else {
                            viewModel.selected.dayOfWeek
                                .getDisplayName(TextStyle.FULL, Locale.getDefault())
                                .uppercase(Locale.getDefault())
                        },
                        color = FigmaColors.Muted,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatLongDate(viewModel.selected),
                        color = FigmaColors.OnDark,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeekArrow(
                        pointsLeft = true,
                        contentDescription = stringResource(R.string.calendar_prev_month),
                        onClick = { viewModel.shiftWeeks(-1) },
                    )
                    WeekArrow(
                        pointsLeft = false,
                        contentDescription = stringResource(R.string.calendar_next_month),
                        onClick = { viewModel.shiftWeeks(1) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            DayStrip(
                start = viewModel.windowStart,
                selected = viewModel.selected,
                today = today,
                marks = viewModel.marks,
                onSelect = viewModel::select,
            )
            Spacer(Modifier.height(20.dp))
        }

        // --- Acik panel ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(ScheduleColors.Sheet)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(12.dp))
            // Tutamak cizgisi — referansta panelin "cekilebilir" oldugunu
            // ima ediyor. Burada cekilmiyor ama panelin nerede basladigini
            // gosteren gorsel isaret olarak duruyor.
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(72.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(ScheduleColors.Handle),
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.schedule_your_plan),
                color = ScheduleColors.OnSheet,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Spacer(Modifier.height(20.dp))
            PlanTimeline(
                plan = viewModel.day,
                selected = viewModel.selected,
                today = today,
                repsThatDay = dashboard.repsByDate[viewModel.selected] ?: 0,
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

/**
 * 14 gunluk serit — iki satir, pazartesi baslangicli.
 *
 * Gun basliklari (Pzt/Sal/...) YALNIZCA BIR KEZ, en ustte: iki satir da ayni
 * sutun duzenini paylasiyor, tekrarlamak gereksiz gurultu olurdu.
 */
@Composable
private fun DayStrip(
    start: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    marks: Map<LocalDate, PlanDayMark>,
    onSelect: (LocalDate) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { index ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = start.plusDays(index.toLong()).dayOfWeek
                            .getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        color = FigmaColors.Muted,
                        fontFamily = MontserratAlternates,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        repeat(2) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { column ->
                    val date = start.plusDays((week * 7 + column).toLong())
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DayCircle(
                            date = date,
                            isSelected = date == selected,
                            isToday = date == today,
                            mark = marks[date],
                            onClick = { onSelect(date) },
                        )
                    }
                }
            }
            if (week == 0) Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DayCircle(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    mark: PlanDayMark?,
    onClick: () -> Unit,
) {
    val planCompleted = mark?.completed == true
    val hasPlan = mark != null && mark.itemCount > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(
                when {
                    // Secili gun her zaman en gucIu vurgu: nerede oldugunu
                    // bilmek, o gunun durumundan once gelir.
                    isSelected -> ScheduleColors.SelectedDay
                    planCompleted -> ScheduleColors.CompletedDay
                    else -> Color.Transparent
                },
            )
            .then(
                when {
                    isSelected -> Modifier
                    isToday -> Modifier.border(1.dp, FigmaColors.OnDark, CircleShape)
                    // Programi olan ama tamamlanmayan gun: yalnizca kenarlik.
                    hasPlan -> Modifier.border(1.dp, FigmaColors.Muted, CircleShape)
                    else -> Modifier.border(1.dp, ScheduleColors.EmptyDayBorder, CircleShape)
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            color = when {
                isSelected || planCompleted -> FigmaColors.Background
                else -> FigmaColors.Muted
            },
            fontFamily = MontserratAlternates,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp,
        )
    }
}

/**
 * Zaman cizgisi — sol ray + kalem basina kart.
 *
 * RAY KARTLARIN SOLUNDA VE SUREKLI: kalemleri birbirine bagladigi icin "bunlar
 * ayni gunun sirasi" bilgisini tasiyor. Ayri ayri kartlar bunu soylemezdi.
 */
@Composable
private fun PlanTimeline(
    plan: PlanDay?,
    selected: LocalDate,
    today: LocalDate,
    repsThatDay: Int,
) {
    // Yuklenmemis durum: hicbir sey cizilmiyor. "Program yok" yazmak, henuz
    // gelmemis veriyi yokluk gibi gosterirdi.
    if (plan == null) return

    if (plan.items.isEmpty()) {
        Column(Modifier.padding(horizontal = 28.dp)) {
            Text(
                text = stringResource(
                    if (selected.isBefore(today)) R.string.schedule_no_plan_past
                    else R.string.schedule_no_plan,
                ),
                color = ScheduleColors.MutedOnSheet,
                fontFamily = MontserratAlternates,
                fontSize = 13.sp,
            )
            // Plansiz da olsa yapilan is gorunur kalmali: aksi halde kullanici
            // "antrenman yaptim ama hicbir yerde yok" der.
            if (repsThatDay > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.schedule_done_without_plan, repsThatDay),
                    color = ScheduleColors.OnSheet,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
            }
        }
        return
    }

    Column(Modifier.padding(horizontal = 20.dp)) {
        plan.items.forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth()) {
                RailNode(
                    completed = item.completed,
                    // Son kalemde ray asagi devam etmiyor: bitmeyen bir cizgi
                    // "devami var" der ve yoktur.
                    drawTail = index < plan.items.lastIndex,
                )
                Spacer(Modifier.width(14.dp))
                PlanCard(item = item, tone = index % TONE_COUNT)
            }
        }
    }
}

/** Ray uzerindeki tek dugum — tamamlandiysa tik, degilse bos daire. */
@Composable
private fun RailNode(completed: Boolean, drawTail: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(32.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (completed) ScheduleColors.CompletedDay else ScheduleColors.PendingNode,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (completed) {
                Text(
                    text = "✓",
                    color = ScheduleColors.OnSheet,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
        if (drawTail) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    // Kart yuksekligi + aralik kadar; kartlar sabit yukseklikte
                    // olmadigi icin bu deger yaklasik ve fazlasi kirpiliyor.
                    .height(RAIL_TAIL_HEIGHT)
                    .background(ScheduleColors.Rail),
            )
        }
    }
}

/**
 * Program kalemi karti.
 *
 * PASTEL RENKLER SIRAYLA DONUYOR ve ANLAM TASIMIYOR — referans tasarimda da
 * boyle. Renge anlam verilseydi (ornegin kirmizi = eksik) tamamlanma bilgisi iki
 * yerde birden anlatilirdi; o bilgi soldaki tikte duruyor.
 */
@Composable
private fun PlanCard(item: PlanItem, tone: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ScheduleColors.tones[tone])
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        item.scheduledTime?.let { time ->
            Text(
                text = formatTime(time),
                color = ScheduleColors.OnSheet,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = exerciseLabel(item.exerciseId),
            color = ScheduleColors.OnSheet,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.schedule_reps_of, item.doneReps, item.targetReps),
            color = ScheduleColors.OnSheetSoft,
            fontFamily = MontserratAlternates,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun WeekArrow(
    pointsLeft: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(13.dp)) {
            val w = size.width
            val h = size.height
            val stroke = w * 0.18f
            val tipX = if (pointsLeft) w * 0.25f else w * 0.75f
            val backX = if (pointsLeft) w * 0.7f else w * 0.3f
            drawLine(
                FigmaColors.OnDark, Offset(backX, 0f), Offset(tipX, h / 2f),
                stroke, StrokeCap.Round,
            )
            drawLine(
                FigmaColors.OnDark, Offset(tipX, h / 2f), Offset(backX, h),
                stroke, StrokeCap.Round,
            )
        }
    }
}

/**
 * "17 Ağustos 2026".
 *
 * Referans "11,December 2022" yaziyor; virgul-bosluk duzeltildi cunku o bir
 * tasarim dizgi hatasi, taklit edilecek bir bicim degil.
 */
private fun formatLongDate(date: LocalDate): String {
    val month = date.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())
    return "${date.dayOfMonth} $month ${date.year}"
}

private fun formatTime(time: LocalTime): String =
    "%02d:%02d".format(time.hour, time.minute)

/**
 * Acik panelin renkleri.
 *
 * `FigmaColors`'a EKLENMEDI: o nesne uygulamanin koyu paletini tanimliyor ve
 * buraya ait acik tonlari oraya koymak, baska ekranlarda yanlislikla
 * kullanilmalarina davetiye olurdu. Bu tonlar tek bir ekrana ait.
 */
private object ScheduleColors {
    val Sheet = Color(0xFFFBFAFA)
    val Handle = Color(0xFFE0DEE4)
    val Rail = Color(0xFFE8E6EC)
    val OnSheet = Color(0xFF262135)
    val OnSheetSoft = Color(0xFF5C5670)
    val MutedOnSheet = Color(0xFF8A8397)

    /** Seritte secili gun — referanstaki pembe. */
    val SelectedDay = Color(0xFFF9C8DE)

    /** Programi tamamlanan gun ve tamamlanan kalem dugumu. */
    val CompletedDay = Color(0xFFEDEBB0)

    val PendingNode = Color(0xFFDDDAE2)
    val EmptyDayBorder = Color(0x33FFFFFF)

    /** Kart tonlari, sirayla. Anlam tasimazlar. */
    val tones = listOf(
        Color(0xFFFAD0E3),
        Color(0xFFEDEBB0),
        Color(0xFFCFE9E4),
    )
}

private val TONE_COUNT = ScheduleColors.tones.size

/** Ray kuyrugu — kart yuksekligine yakin bir yaklasiklik. */
private val RAIL_TAIL_HEIGHT = 96.dp
