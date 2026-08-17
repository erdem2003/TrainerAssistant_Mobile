package com.bitirmeprojesi.trainerasistantmobile.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.progress.PersonalRecords
import com.bitirmeprojesi.trainerasistant.core.progress.SleepInsight
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.exerciseLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Istatistik sekmesi — referans tasarim (Figma 1:510).
 *
 * ★ TEMA SCHEDULE'IN TERSI ★
 * Schedule'da ust koyu / alt acik; burada ust ACIK / alt KOYU. Referans
 * tasarimin kendi tercihi ve oldugu gibi uygulaniyor. Renkler [StatColors]
 * altinda yerel tutuluyor — `FigmaColors` uygulamanin koyu paletini tanimliyor
 * ve buraya ait acik tonlari oraya koymak baska ekranlara sizmalarina davetiye
 * olurdu.
 *
 * ★ OLCULEN ILE TAHMIN EDILEN AYRI ★
 * Tekrar, set, sure ve temiz tekrar orani DOGRUDAN sayilmis veri. Kalori bir
 * MODEL ciktisi (MET × kilo × sure) ve hata payi ±%40 — bu yuzden "~" ile
 * gosteriliyor ve kilo girilmemisse hic gosterilmiyor.
 */
@Composable
fun StatisticScreen(
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel(),
) {
    LaunchedEffect(Unit) { viewModel.refresh() }

    val today = remember { LocalDate.now() }
    val current = viewModel.current
    // Su diyalogu BU EKRANA ait: suyu okuyan ve yazan ViewModel burada. Kabuk
    // seviyesine tasimak, kabuğun istatistik ViewModel'ini de tutmasi demekti.
    var waterDialog by remember { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }

    if (waterDialog) {
        WaterDialog(
            currentMl = viewModel.todayWaterMl,
            saving = viewModel.savingWater,
            onAdd = viewModel::addWater,
            onReset = viewModel::resetWater,
            onDismiss = { waterDialog = false },
        )
    }

    if (sleepDialog) {
        SleepDialog(
            currentMinutes = viewModel.todaySleepMinutes,
            saving = viewModel.savingSleep,
            // Kaydetme BASARILI olunca kapaniyor; hemen kapatmak, sunucu hata
            // dondurdugunde kullanicinin girdigini kaybetmesi demekti.
            onSave = { viewModel.setSleep(it); sleepDialog = false },
            onClear = { viewModel.clearSleep(); sleepDialog = false },
            onDismiss = { sleepDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StatColors.Top)
            .verticalScroll(rememberScrollState()),
    ) {
        // --- Acik ust bolum ---
        Column(Modifier.padding(horizontal = FigmaDimens.ScreenPadding)) {
            Spacer(Modifier.height(28.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = formatToday(today),
                        color = StatColors.MutedOnTop,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.stat_title_long),
                        color = StatColors.OnTop,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                    )
                }
                AverageBadge(
                    label = stringResource(viewModel.period.averageLabelRes()),
                    calories = viewModel.averageCalories,
                )
            }

            Spacer(Modifier.height(20.dp))
            PeriodSelector(
                selected = viewModel.period,
                onSelect = viewModel::selectPeriod,
            )
            Spacer(Modifier.height(22.dp))
        }

        // --- Koyu panel ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .background(FigmaColors.Background)
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(72.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(FigmaColors.Surface),
            )

            Spacer(Modifier.height(18.dp))
            CalorieChart(
                buckets = viewModel.buckets,
                selected = current?.start,
                onSelect = viewModel::selectBucket,
                hasWeight = viewModel.averageCalories != null,
            )

            // ★ ANTRENMAN KARTLARI VE GUNLUK KAYIT KARTLARI AYRI GRUPLAR ★
            // Ust grup OLCULEN antrenman verisi, alt grup kullanicinin ELLE
            // girdigi gunluk kayitlar. Ayni izgaraya koymak, beyan edilen bir
            // sayiyi olculmus gibi gosterirdi.
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = stringResource(R.string.stat_card_duration),
                    value = formatDuration(viewModel.totalActiveSeconds),
                    tone = StatColors.CardMint,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = stringResource(R.string.stat_reps),
                    value = viewModel.totalReps.toString(),
                    tone = StatColors.CardGrey,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = stringResource(R.string.stat_clean_title),
                    value = "%${(viewModel.cleanRepRatio * 100).roundToInt()}",
                    tone = StatColors.CardGrey,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = stringResource(R.string.stat_workouts),
                    value = viewModel.totalWorkouts.toString(),
                    tone = StatColors.CardGrey,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.stat_daily_log),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = stringResource(R.string.stat_card_water),
                    value = stringResource(R.string.unit_ml, current?.waterMl ?: 0),
                    tone = StatColors.CardBlue,
                    onClick = { waterDialog = true },
                    hint = stringResource(R.string.stat_water_add),
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = stringResource(R.string.stat_card_sleep),
                    // ORTALAMA gosteriliyor, toplam degil — bkz.
                    // `StatBucket.sleepMinutes`. Kayit yoksa tire.
                    value = current?.sleepMinutes?.let { formatSleep(it) } ?: "—",
                    tone = StatColors.CardLilac,
                    onClick = { sleepDialog = true },
                    hint = stringResource(
                        if (viewModel.period == StatPeriod.DAY) R.string.stat_sleep_add
                        else R.string.stat_sleep_average,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            viewModel.records?.let { records ->
                Spacer(Modifier.height(26.dp))
                RecordsSection(records)
            }

            Spacer(Modifier.height(26.dp))
            BodyMetricsSection(
                weightKg = viewModel.weightKg,
                heightCm = viewModel.heightCm,
                totalReps = viewModel.totalReps,
            )

            viewModel.sleepInsight?.let { insight ->
                Spacer(Modifier.height(26.dp))
                SleepInsightSection(insight)
            }

            if (viewModel.formTrend.isNotEmpty()) {
                Spacer(Modifier.height(26.dp))
                FormTrendSection(items = viewModel.formTrend)
            }

            current?.takeIf { it.workouts > 0 }?.let { bucket ->
                Spacer(Modifier.height(26.dp))
                SelectedBucketDetail(bucket = bucket)
            }

            viewModel.error?.let {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = it,
                    color = FigmaColors.Error,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { viewModel.dismissError() },
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Sag ust rozet — donem ortalamasi. */
@Composable
private fun AverageBadge(label: String, calories: Float?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = label,
                color = StatColors.MutedOnTop,
                fontFamily = MontserratAlternates,
                fontSize = 10.sp,
            )
            Text(
                // Kilo girilmemisse kalori HESAPLANAMAZ ve tire gosteriliyor.
                // Varsayilan bir kilo atamak hayali bir sayi uretirdi.
                text = calories?.let { "~${it.roundToInt()} KCAL" } ?: "—",
                color = StatColors.OnTop,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(StatColors.BadgeCircle),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(16.dp)) {
                val w = size.width
                val stroke = w * 0.16f
                // Sag yukari ok.
                drawLine(
                    StatColors.OnTop, Offset(w * 0.15f, w * 0.85f),
                    Offset(w * 0.85f, w * 0.15f), stroke, StrokeCap.Round,
                )
                drawLine(
                    StatColors.OnTop, Offset(w * 0.40f, w * 0.15f),
                    Offset(w * 0.85f, w * 0.15f), stroke, StrokeCap.Round,
                )
                drawLine(
                    StatColors.OnTop, Offset(w * 0.85f, w * 0.15f),
                    Offset(w * 0.85f, w * 0.60f), stroke, StrokeCap.Round,
                )
            }
        }
    }
}

/** Gun / Hafta / Ay secici — referanstaki uc bolmeli hap. */
@Composable
private fun PeriodSelector(selected: StatPeriod, onSelect: (StatPeriod) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(StatColors.SelectorTrack)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StatPeriod.entries.forEach { entry ->
            val active = entry == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (active) FigmaColors.Background else Color.Transparent)
                    .clickable { onSelect(entry) }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(entry.labelRes()),
                    color = if (active) FigmaColors.OnDark else StatColors.MutedOnTop,
                    fontFamily = MontserratAlternates,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

/**
 * Kalori grafigi — referanstaki ince dikey cubuklar.
 *
 * ★ SECILI CUBUK KALIN VE KOYU ★
 * Referansta secili gun genis bir hap ve ustunde bir isaret var. Renkle degil
 * KALINLIKLA ayrisiyor cunku kart zaten sari; ikinci bir renk okunmazdi.
 *
 * ★ KILO YOKSA TEKRAR SAYISI CIZILIYOR ★
 * Kalori hesaplanamiyorsa grafigi bos birakmak yerine olculen bir sey
 * gosteriliyor ve baslik da ona gore degisiyor. Bos grafik "veri yok" der,
 * oysa veri var — yalnizca kalori tahmini icin kilo eksik.
 */
@Composable
private fun CalorieChart(
    buckets: List<StatBucket>,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    hasWeight: Boolean,
) {
    val values = buckets.map { if (hasWeight) (it.calories ?: 0f) else it.reps.toFloat() }
    val max = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
    val currentValue = buckets.firstOrNull { it.start == selected }
        ?.let { if (hasWeight) it.calories ?: 0f else it.reps.toFloat() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(StatColors.ChartCard)
            .padding(20.dp),
    ) {
        Text(
            text = stringResource(
                if (hasWeight) R.string.stat_chart_calories else R.string.stat_chart_reps,
            ),
            color = StatColors.OnTop,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
        Text(
            text = if (hasWeight) {
                stringResource(R.string.stat_chart_calories_value, currentValue?.roundToInt() ?: 0)
            } else {
                stringResource(R.string.stat_chart_reps_value, currentValue?.roundToInt() ?: 0)
            },
            color = StatColors.MutedOnCard,
            fontFamily = MontserratAlternates,
            fontSize = 13.sp,
        )

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            buckets.forEachIndexed { index, bucket ->
                val value = values[index]
                val isSelected = bucket.start == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(bucket.start) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight(
                                // En az %6: sifir degerli kova da dokunulabilir
                                // kalmali, yoksa o gune tiklanamazdi.
                                (value / max).coerceIn(0.06f, 1f),
                            )
                            .width(if (isSelected) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) StatColors.BarSelected else StatColors.Bar,
                            ),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = bucket.label,
                        color = if (isSelected) StatColors.OnTop else StatColors.MutedOnCard,
                        fontFamily = MontserratAlternates,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    tone: Color,
    modifier: Modifier = Modifier,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(tone)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
    ) {
        Text(
            text = title,
            color = StatColors.MutedOnCard,
            fontFamily = MontserratAlternates,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = StatColors.OnTop,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
        )
        hint?.let {
            Spacer(Modifier.height(4.dp))
            Text(
                text = it,
                color = StatColors.MutedOnCard,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
            )
        }
    }
}

/**
 * Kisisel rekorlar.
 *
 * ★ DONEM SECIMINDEN ETKILENMIYOR ★
 * Sayfanin geri kalani Gun/Hafta/Ay'a gore degisiyor; rekor ise tanimi geregi
 * tum zamanlarin en iyisi. Baslikta bu acikca yaziyor, yoksa kullanici
 * "bu hafta 18 tekrarlik set yapmadim ki" der.
 *
 * Form rekoru KOSULLU gosteriliyor: az tekrarli bir antrenman kolayca
 * "hatasiz" cikar ve bu bir rekor degil. Esik `:core`'da tanimli
 * (`ProgressStats.MIN_REPS_FOR_FORM_RECORD`).
 */
@Composable
private fun RecordsSection(records: PersonalRecords) {
    Column {
        Text(
            text = stringResource(R.string.progress_records),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.stat_records_note),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 10.sp,
        )

        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FigmaColors.Surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailRow(
                stringResource(R.string.record_best_set),
                stringResource(R.string.stat_chart_reps_value, records.bestSetReps),
            )
            DetailRow(
                stringResource(R.string.record_best_session),
                stringResource(R.string.stat_chart_reps_value, records.bestSessionReps),
            )
            DetailRow(
                stringResource(R.string.record_longest_streak),
                stringResource(R.string.stat_streak_unit, records.longestStreak),
            )
            records.bestFormRatio?.let {
                DetailRow(
                    stringResource(R.string.record_best_form),
                    "%${(it * 100).roundToInt()}",
                )
            }
        }
    }
}

/**
 * Beyan edilen olculerden turetilen metrikler.
 *
 * ★ OLCULEN VERIDEN AYRI BIR BOLUMDE ★
 * Yukaridaki kartlar (sure, tekrar, temiz oran) uygulamanin SAYDIGI seyler.
 * VKI ve hacim ise kullanicinin BEYAN ETTIGI kilo ve boydan turuyor. Ayni
 * izgaraya koymak, beyani olcum gibi gosterirdi.
 *
 * ★ HACIM KALORIDEN DAHA GUVENILIR ★
 * `volumeKg` = toplam tekrar × vucut agirligi. Tahmin degil, iki sayinin
 * carpimi. Kalori bir MODEL ciktisiyken (±%40) hacim dogrudan veriden geliyor —
 * kuvvet antrenmaninda gelismenin standart olcusu de zaten budur.
 */
@Composable
private fun BodyMetricsSection(weightKg: Float?, heightCm: Float?, totalReps: Int) {
    val bmi = HealthMetrics.bodyMassIndex(weightKg, heightCm)
    val volume = HealthMetrics.volumeKg(totalReps, weightKg)
    val unset = stringResource(R.string.value_unset)

    Column {
        Text(
            text = stringResource(R.string.stat_body_section),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FigmaColors.Surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BodyMetricRow(
                title = stringResource(R.string.metric_bmi),
                value = bmi?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: unset,
                note = stringResource(R.string.metric_bmi_caveat),
            )
            BodyMetricRow(
                title = stringResource(R.string.metric_volume),
                value = volume?.let {
                    stringResource(
                        R.string.unit_kg,
                        String.format(Locale.getDefault(), "%,.0f", it),
                    )
                } ?: unset,
                note = stringResource(R.string.metric_volume_note),
            )
        }
        if (weightKg == null || heightCm == null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.profile_metrics_hint),
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 10.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun BodyMetricRow(title: String, value: String, note: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
            Text(
                text = value,
                color = FigmaColors.Accent,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = note,
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 10.sp,
            lineHeight = 15.sp,
        )
    }
}

/**
 * Uyku — form kalitesi karsilastirmasi.
 *
 * ★ "ILISKILI" DENIYOR, "SEBEP" DENMIYOR ★
 * Az uyunan gunlerde form hatasinin artmasi uykunun sebep oldugunu kanitlamaz;
 * ayni gun stresli olmak ya da yorgun olmak hem uykuyu hem formu etkiliyor
 * olabilir. Bu yuzden metin bir GOZLEM cumlesi ve altinda cekince yaziyor —
 * "daha cok uyu, formun duzelir" demiyoruz.
 *
 * ★ VERI YETERSIZSE SAYI DEGIL, EKSIGIN KENDISI GOSTERILIYOR ★
 * Uc gunluk veriyle "%30'a karsi %18" yazmak, olmayan bir bulguyu varmis gibi
 * sunmak olurdu. Kullanici kac gun daha gerektigini goruyor.
 */
@Composable
private fun SleepInsightSection(insight: SleepInsight) {
    Column {
        Text(
            text = stringResource(R.string.sleep_insight_title),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FigmaColors.Surface)
                .padding(16.dp),
        ) {
            when (insight) {
                is SleepInsight.Ready -> {
                    Text(
                        text = stringResource(
                            if (insight.worseWhenTired) R.string.sleep_insight_worse
                            else R.string.sleep_insight_better,
                            insight.gapPoints.roundToInt(),
                        ),
                        color = FigmaColors.OnDark,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SleepGroupTile(
                            label = stringResource(R.string.sleep_group_low),
                            sleep = formatSleep(insight.lowSleepAvgMinutes),
                            errorRate = insight.lowErrorRate,
                            days = insight.lowSleepDays,
                            highlight = insight.worseWhenTired,
                            modifier = Modifier.weight(1f),
                        )
                        SleepGroupTile(
                            label = stringResource(R.string.sleep_group_high),
                            sleep = formatSleep(insight.highSleepAvgMinutes),
                            errorRate = insight.highErrorRate,
                            days = insight.highSleepDays,
                            highlight = !insight.worseWhenTired,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(
                            R.string.sleep_insight_caveat,
                            formatSleep(insight.medianMinutes),
                        ),
                        color = FigmaColors.Muted,
                        fontFamily = MontserratAlternates,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                    )
                }

                is SleepInsight.NeedMoreData -> Text(
                    text = stringResource(
                        R.string.sleep_insight_need_more,
                        insight.daysWithBoth,
                        insight.daysRequired,
                    ),
                    color = FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )

                SleepInsight.NotDistinguishable -> Text(
                    text = stringResource(R.string.sleep_insight_too_similar),
                    color = FigmaColors.Muted,
                    fontFamily = MontserratAlternates,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }
        }
    }
}

/** Bir uyku grubunun kutusu — ortalama uyku ve o gunlerdeki hata orani. */
@Composable
private fun SleepGroupTile(
    label: String,
    sleep: String,
    errorRate: Float,
    days: Int,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(FigmaColors.Dark)
            .padding(14.dp),
    ) {
        Text(
            text = label,
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 10.sp,
        )
        Text(
            text = sleep,
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            // Kotu olan taraf HATA rengiyle: iki sayiyi yan yana koyup
            // hangisinin kotu oldugunu kullaniciya hesaplatmak gereksiz.
            text = "%${(errorRate * 100).roundToInt()}",
            color = if (highlight) FigmaColors.Error else FigmaColors.Accent,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
        )
        Text(
            text = stringResource(R.string.sleep_group_error_rate, days),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 10.sp,
        )
    }
}

/**
 * Form hatasi trendi.
 *
 * ★ IYILESME VE KOTULESME AYNI EKRANDA ★
 * Yalnizca iyilesenleri gostermek koclugu yalanci yapardi. Kotulesen bir hata
 * tam da kullanicinin gormesi gereken sey.
 */
@Composable
private fun FormTrendSection(items: List<FormTrendItem>) {
    Column {
        Text(
            text = stringResource(R.string.stat_form_trend),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.stat_form_trend_note),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 11.sp,
        )

        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FigmaColors.Surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = formErrorLabel(item.error),
                            color = FigmaColors.OnDark,
                            fontFamily = MontserratAlternates,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        )
                        Text(
                            text = stringResource(
                                R.string.stat_form_trend_rates,
                                (item.earlierRate * 100).roundToInt(),
                                (item.recentRate * 100).roundToInt(),
                            ),
                            color = FigmaColors.Muted,
                            fontFamily = MontserratAlternates,
                            fontSize = 11.sp,
                        )
                    }
                    Text(
                        text = if (item.improved) {
                            stringResource(
                                R.string.stat_trend_down,
                                ((item.earlierRate - item.recentRate) * 100).roundToInt(),
                            )
                        } else {
                            stringResource(
                                R.string.stat_trend_up,
                                ((item.recentRate - item.earlierRate) * 100).roundToInt(),
                            )
                        },
                        color = if (item.improved) FigmaColors.Accent else FigmaColors.Error,
                        fontFamily = MontserratAlternates,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

/** Secili kovanin egzersiz kirilimi. */
@Composable
private fun SelectedBucketDetail(bucket: StatBucket) {
    Column {
        Text(
            text = stringResource(R.string.stat_bucket_detail),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FigmaColors.Surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailRow(
                stringResource(R.string.stat_workouts),
                bucket.workouts.toString(),
            )
            DetailRow(stringResource(R.string.stat_sets), bucket.sets.toString())
            DetailRow(stringResource(R.string.stat_reps), bucket.reps.toString())
            DetailRow(
                stringResource(R.string.stat_card_duration),
                formatDuration(bucket.activeSeconds),
            )
            bucket.calories?.let {
                DetailRow(
                    stringResource(R.string.metric_calories),
                    "~${it.roundToInt()} kcal",
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.metric_calories_caveat),
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = FigmaColors.Muted,
            fontFamily = MontserratAlternates,
            fontSize = 13.sp,
        )
        Text(
            text = value,
            color = FigmaColors.OnDark,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
    }
}

private fun StatPeriod.labelRes(): Int = when (this) {
    StatPeriod.DAY -> R.string.stat_period_day
    StatPeriod.WEEK -> R.string.stat_period_week
    StatPeriod.MONTH -> R.string.stat_period_month
}

private fun StatPeriod.averageLabelRes(): Int = when (this) {
    StatPeriod.DAY -> R.string.stat_avg_daily
    StatPeriod.WEEK -> R.string.stat_avg_weekly
    StatPeriod.MONTH -> R.string.stat_avg_monthly
}

/**
 * Form hatasi adi → gorunen metin.
 *
 * `set_error_*_short` YENIDEN KULLANILIYOR: ayni etiketler ilerleme ekraninda
 * da var ve ikinci bir kume tanimlamak, ayni hatanin iki ekranda farkli
 * adlandirilmasiyla biterdi. (`form_*` ise sesli koclugun TAM CUMLELERI —
 * "Kalçanı yukarı al" — bir liste etiketi degil.)
 *
 * `:core`'daki `FormError` enum'i yerine METIN eslemesi: sunucu hata adlarini
 * string olarak donduruyor (service-contract §7) ve bilinmeyen bir ad
 * cokertmemeli — ciplak haliyle gosteriliyor.
 */
@Composable
private fun formErrorLabel(raw: String): String = when (raw) {
    "HIP_SAG" -> stringResource(R.string.set_error_hip_sag_short)
    "HIP_PIKE" -> stringResource(R.string.set_error_hip_pike_short)
    "INSUFFICIENT_DEPTH" -> stringResource(R.string.set_error_depth_short)
    "PARTIAL_LOCKOUT" -> stringResource(R.string.set_error_lockout_short)
    "TOO_FAST" -> stringResource(R.string.set_error_too_fast_short)
    "INSUFFICIENT_FLEXION" -> stringResource(R.string.set_error_flexion_short)
    "INCOMPLETE_RETURN" -> stringResource(R.string.set_error_return_short)
    "FEET_LIFT" -> stringResource(R.string.set_error_feet_lift_short)
    "EXCESSIVE_FORWARD_LEAN" -> stringResource(R.string.set_error_forward_lean_short)
    "HEEL_LIFT" -> stringResource(R.string.set_error_heel_lift_short)
    "INCOMPLETE_EXTENSION" -> stringResource(R.string.set_error_extension_short)
    else -> raw
}

private fun formatToday(today: LocalDate): String {
    val month = today.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())
    return "${today.dayOfMonth} $month ${today.year}".uppercase(Locale.getDefault())
}

/**
 * Acik ust bolumun ve kartlarin renkleri.
 *
 * `FigmaColors`'a EKLENMEDI: o nesne uygulamanin KOYU paletini tanimliyor.
 * Buradaki acik tonlar tek bir ekrana ait ve oraya konsalardi baska ekranlarda
 * yanlislikla kullanilirlardi.
 */
private object StatColors {
    val Top = Color(0xFFFBFAFA)
    val OnTop = Color(0xFF262135)
    val MutedOnTop = Color(0xFF8A8397)
    val SelectorTrack = Color(0xFFE4E2E8)
    val BadgeCircle = Color(0xFFF9C8DE)

    /** Grafik karti — referanstaki soluk sari. */
    val ChartCard = Color(0xFFEDEBB0)
    val MutedOnCard = Color(0xFF6B6579)
    val Bar = Color(0xFFB9B584)
    val BarSelected = Color(0xFF262135)

    val CardMint = Color(0xFFCFE9E4)
    val CardBlue = Color(0xFFCBDDF2)
    val CardLilac = Color(0xFFDDD3F0)
    val CardGrey = Color(0xFFE4E2E8)
}
