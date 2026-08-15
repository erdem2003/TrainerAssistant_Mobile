package com.bitirmeprojesi.trainerasistantmobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.progress.FormTrendPoint
import com.bitirmeprojesi.trainerasistant.core.progress.PersonalRecords
import com.bitirmeprojesi.trainerasistantmobile.R
import kotlin.math.roundToInt

/**
 * Ilerleme ekrani: gunluk hedef, seri, rekorlar ve form egilimi.
 *
 * SIRALAMA BILINCLI — en degisken bilgi en ustte:
 * bugunun hedefi her gun degisir ve kullanicinin ekrani actigi an merak ettigi
 * sey odur. Rekorlar haftalarca sabit kalir; form egilimi ise en degerli ama en
 * yavas degisen bilgi, o yuzden en altta ve en genis.
 */
@Composable
fun ProgressScreen(
    todayReps: Int,
    goalReps: Int,
    streak: Int,
    records: PersonalRecords,
    trend: List<FormTrendPoint>,
    trendError: FormError,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        GoalCard(todayReps = todayReps, goalReps = goalReps, streak = streak)
        RecordsCard(records)
        TrendCard(trend = trend, error = trendError)
    }
}

@Composable
private fun GoalCard(todayReps: Int, goalReps: Int, streak: Int) {
    Card(title = stringResource(R.string.progress_today)) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = todayReps.toString(),
                fontSize = 52.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.progress_of_goal, goalReps),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        LinearProgressIndicator(
            progress = {
                if (goalReps <= 0) 0f else (todayReps.toFloat() / goalReps).coerceIn(0f, 1f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
        )

        // Seri yalnizca VARSA gosteriliyor. "0 günlük seri" yazmak, henuz
        // baslamamis birine basarisizlik gibi gorunur.
        if (streak > 0) {
            Text(
                text = stringResource(R.string.progress_streak, streak),
                fontSize = 15.sp,
                color = STREAK_COLOR,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun RecordsCard(records: PersonalRecords) {
    Card(title = stringResource(R.string.progress_records)) {
        RecordRow(stringResource(R.string.record_best_set), records.bestSetReps.toString())
        RecordRow(stringResource(R.string.record_best_session), records.bestSessionReps.toString())
        RecordRow(stringResource(R.string.record_longest_streak), records.longestStreak.toString())
        records.bestFormRatio?.let { ratio ->
            RecordRow(
                stringResource(R.string.record_best_form),
                "%${(ratio * 100).roundToInt()}",
            )
        }
    }
}

@Composable
private fun RecordRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Form hatasi orani zaman icinde.
 *
 * BU EKRANIN VAROLUS SEBEBI. "Kalca sarkman azaliyor" cumlesini kurabilen baska
 * bir uygulama yok — cunku baskasinda tekrar basina form verisi yok.
 *
 * Oran gosteriliyor, sayi degil: cok tekrar yapilan bir gun daha kotu gorunmemeli.
 */
@Composable
private fun TrendCard(trend: List<FormTrendPoint>, error: FormError) {
    Card(title = stringResource(R.string.progress_form_trend)) {
        Text(
            text = stringResource(labelFor(error)),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (trend.size < 2) {
            // Tek noktali bir "egilim" yaniltici olur; egilim en az iki olcum ister.
            Text(
                text = stringResource(R.string.progress_trend_empty),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Card
        }

        TrendChart(
            trend = trend,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(top = 8.dp),
        )

        val first = trend.first().errorRate
        val last = trend.last().errorRate
        val change = ((last - first) * 100).roundToInt()

        Text(
            text = when {
                change < 0 -> stringResource(R.string.trend_improved, -change)
                change > 0 -> stringResource(R.string.trend_worsened, change)
                else -> stringResource(R.string.trend_flat)
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = if (change <= 0) TREND_GOOD else TREND_BAD,
        )
    }
}

@Composable
private fun TrendChart(trend: List<FormTrendPoint>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    Canvas(modifier = modifier) {
        // Olcek her zaman 0'dan baslar: degisken taban, kucuk bir iyilesmeyi
        // dramatik gosterip yaniltir.
        val maxRate = maxOf(trend.maxOf { it.errorRate }, 0.1f)
        val stepX = if (trend.size > 1) size.width / (trend.size - 1) else size.width

        listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = size.height * fraction
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        val points = trend.mapIndexed { index, point ->
            Offset(index * stepX, size.height * (1f - point.errorRate / maxRate))
        }

        points.zipWithNext { a, b ->
            drawLine(lineColor, a, b, strokeWidth = 4f)
        }

        // Son nokta vurgulu: kullanicinin BUGUN nerede oldugu en onemli bilgi.
        points.lastOrNull()?.let { drawCircle(lineColor, radius = 7f, center = it) }
    }
}

@Composable
private fun Card(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}


private fun labelFor(error: FormError): Int = when (error) {
    FormError.HIP_SAG -> R.string.set_error_hip_sag_short
    FormError.HIP_PIKE -> R.string.set_error_hip_pike_short
    FormError.INSUFFICIENT_DEPTH -> R.string.set_error_depth_short
    FormError.PARTIAL_LOCKOUT -> R.string.set_error_lockout_short
    FormError.TOO_FAST -> R.string.set_error_too_fast_short
}

private val STREAK_COLOR = Color(0xFFE0913C)
private val TREND_GOOD = Color(0xFF3E9E68)
private val TREND_BAD = Color(0xFFC2610A)
