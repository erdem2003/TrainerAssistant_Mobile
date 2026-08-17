package com.bitirmeprojesi.trainerasistantmobile.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DayReps
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.InfoCard
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ProgressBar
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.SectionTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.relativeDays
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Anasayfa.
 *
 * UC BLOK, SIRASI KASITLI:
 *   1. haftalik grafik   — "nasil gidiyorum"
 *   2. gunluk hedef      — "bugun ne kadar kaldi"
 *   3. antrenmana basla  — "ne yapmaliyim"
 *
 * Referans tasarimda grafik en ustte ve bu dogru: kullanicinin ilk gordugu sey
 * kendi ilerlemesi olmali, uygulamanin ondan istedigi sey degil.
 *
 * DIKEY KAYDIRILABILIR: bugun icerik bir ekrana siğiyor ama kalori, su ve uyku
 * takibi buraya gelecek. Sabit `Column` olsaydi dorduncu blok eklendiginde
 * icerik sessizce tasardi — kaydirma simdi eklenmesi ucuz, sonra degil.
 *
 * SAYILAR UYDURULMUYOR: veri gelmediyse grafik bos cizilir ve hedef "0/N" gosterir.
 * Ornek veriyle doldurmak, calisiyormus gibi gorunen bir ekran uretirdi.
 */
@Composable
fun HomeScreen(
    onStartWorkout: () -> Unit,
    onEditGoal: () -> Unit,
    onEditPlan: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FigmaDimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.home_greeting),
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
        )
        Text(
            text = stringResource(R.string.home_subtitle),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 14.sp,
        )

        Spacer(Modifier.height(24.dp))
        SectionTitle(stringResource(R.string.home_week_title))
        Spacer(Modifier.height(10.dp))
        WeeklyRepsChart(week = viewModel.week)

        Spacer(Modifier.height(26.dp))
        TodayPlanCard(plan = viewModel.todayPlan, onEdit = onEditPlan)

        Spacer(Modifier.height(18.dp))
        DailyGoalCard(
            todayReps = viewModel.todayReps,
            goalReps = viewModel.dailyGoalReps,
            progress = viewModel.goalProgress,
            reached = viewModel.goalReached,
            onEdit = onEditGoal,
        )

        Spacer(Modifier.height(18.dp))
        StartWorkoutRow(
            lastDate = viewModel.lastWorkoutDate,
            lastReps = viewModel.lastWorkoutReps,
            onStart = onStartWorkout,
        )

        viewModel.error?.let {
            Spacer(Modifier.height(14.dp))
            Text(
                text = it,
                color = FigmaColors.Error,
                fontFamily = MontserratAlternates,
                fontSize = 13.sp,
                modifier = Modifier.clickable { viewModel.dismissError() },
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Son yedi gunun tekrar sayisi.
 *
 * CIZGI GRAFIK, CUBUK DEGIL: referans tasarimda cizgi var ve burada da dogru
 * secim — gunluk tekrar sayisi SUREKLI bir egilim, kategorik bir karsilastirma
 * degil. Cubuklar gunleri birbirinden bagimsizmis gibi gosterirdi.
 *
 * OLCEK EN YUKSEK GUNE GORE: sabit bir tavan (ornegin 100) kullanilsaydi, az
 * tekrar yapan bir kullanicinin grafigi hep dumduz gorunurdu.
 */
@Composable
private fun WeeklyRepsChart(week: List<DayReps>, modifier: Modifier = Modifier) {
    val maxReps = (week.maxOfOrNull { it.reps } ?: 0).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CHART_HEIGHT),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (week.size < 2) return@Canvas

                val stepX = size.width / (week.size - 1)
                // Ust ve altta pay: tepe nokta kirpilmasin, dip cizgiye yapismasin.
                val top = size.height * 0.12f
                val usable = size.height * 0.76f

                val points = week.mapIndexed { i, day ->
                    Offset(
                        x = i * stepX,
                        y = top + usable * (1f - day.reps.toFloat() / maxReps),
                    )
                }

                val line = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    // Yumusatma: komsu noktalarin ORTASINDAN gecen kuadratik
                    // egri. Duz cizgiler kirik gorunuyordu.
                    for (i in 0 until points.size - 1) {
                        val a = points[i]
                        val b = points[i + 1]
                        quadraticBezierTo(a.x, a.y, (a.x + b.x) / 2f, (a.y + b.y) / 2f)
                    }
                    lineTo(points.last().x, points.last().y)
                }

                // Cizginin altini hafif doldurmak egilimi okunur kiliyor.
                val fill = Path().apply {
                    addPath(line)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    path = fill,
                    brush = Brush.verticalGradient(
                        listOf(FigmaColors.Accent.copy(alpha = 0.18f), Color.Transparent),
                    ),
                )
                drawPath(line, color = FigmaColors.Accent, style = Stroke(width = 3.dp.toPx()))

                // Bugunun noktasi vurgulaniyor.
                week.indexOfFirst { it.isToday }.takeIf { it >= 0 }?.let { i ->
                    drawCircle(FigmaColors.Background, radius = 7.dp.toPx(), center = points[i])
                    drawCircle(FigmaColors.Accent, radius = 5.dp.toPx(), center = points[i])
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            week.forEach { day ->
                Text(
                    // Sabit "tr" degil: metinler values/ + values-en/ olarak
                    // ikiye ayrilmis, gun adi da onlarla ayni dilde olmali.
                    text = day.date.dayOfWeek.getDisplayName(
                        TextStyle.SHORT,
                        Locale.getDefault(),
                    ),
                    color = if (day.isToday) FigmaColors.OnDark else FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

/**
 * Bugunun programi — egzersiz basina hedef ve ilerleme.
 *
 * ★ NEDEN GUNLUK HEDEF KARTININ USTUNDE ★
 * Program SOMUT bir yapilacaklar listesi ("5 sinav, 8 mekik"); gunluk hedef ise
 * toplam bir hacim sayisi. Kullanici once ne yapacagini, sonra genel durumunu
 * gormek istiyor.
 *
 * IKISI DE DURUYOR cunku farkli sorulari cevapliyorlar: program "bugun neyi
 * bitirmem lazim", gunluk hedef "toplamda ne kadar tekrar yaptim". Programi
 * ekleyip hedefi silmek, kullanicinin halihazirda ayarladigi bir seyi sessizce
 * kaldirmak olurdu.
 *
 * YUKLENMEMIS ILE BOS AYRI: `plan == null` iken hicbir sey cizilmiyor. "Program
 * olustur" gostermek, var olan programi yokmus gibi gosterip uzerine yazmaya
 * davet etmek olurdu.
 */
@Composable
private fun TodayPlanCard(
    plan: PlanDay?,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (plan == null) return

    InfoCard(modifier = modifier, onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.plan_today_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
            Text(
                text = stringResource(
                    if (plan.isEmpty) R.string.plan_create else R.string.plan_edit,
                ),
                color = FigmaColors.Accent,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
        }

        if (plan.isEmpty) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.plan_empty),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )
            return@InfoCard
        }

        plan.items.forEach { item ->
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = exerciseLabel(item.exerciseId),
                    color = FigmaColors.OnDark,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                )
                Text(
                    // Tamamlandiysa kalan sayi yerine "Tamam": "0 kaldı" teknik
                    // olarak dogru ama basariyi bir eksiklik gibi okutuyor.
                    text = if (item.completed) {
                        stringResource(R.string.plan_item_done)
                    } else {
                        stringResource(R.string.plan_remaining, item.remaining)
                    },
                    color = if (item.completed) FigmaColors.Accent else FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(6.dp))
            ProgressBar(progress = item.progress, height = 7.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.plan_progress, item.doneReps, item.targetReps),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 11.sp,
            )
        }

        if (plan.completed) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.plan_all_done),
                color = FigmaColors.Accent,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
        }
    }
}

/** Gunluk hedef — bugunku tekrar / hedef, duzenlenebilir. */
@Composable
private fun DailyGoalCard(
    todayReps: Int,
    goalReps: Int,
    progress: Float,
    reached: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfoCard(modifier = modifier, onClick = onEdit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_goal_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
            Text(
                text = stringResource(R.string.home_goal_progress, todayReps, goalReps),
                color = if (reached) FigmaColors.Accent else FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }

        Spacer(Modifier.height(12.dp))
        ProgressBar(progress = progress)

        Spacer(Modifier.height(10.dp))
        Text(
            text = if (reached) {
                stringResource(R.string.home_goal_done)
            } else {
                stringResource(
                    R.string.home_goal_remaining,
                    (goalReps - todayReps).coerceAtLeast(0),
                )
            },
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 12.sp,
        )
    }
}

/** Antrenmana baslama satiri + son antrenman bilgisi. */
@Composable
private fun StartWorkoutRow(
    lastDate: LocalDate?,
    lastReps: Int,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_workout_title),
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
            )
            Text(
                text = lastDate?.let {
                    stringResource(R.string.home_last_workout, relativeDays(it), lastReps)
                } ?: stringResource(R.string.home_no_workout),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(FigmaColors.Accent)
                .clickable(onClick = onStart)
                .padding(horizontal = 26.dp, vertical = 14.dp),
        ) {
            Text(
                text = stringResource(R.string.home_start),
                color = FigmaColors.Background,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
    }
}

private val CHART_HEIGHT = 150.dp
