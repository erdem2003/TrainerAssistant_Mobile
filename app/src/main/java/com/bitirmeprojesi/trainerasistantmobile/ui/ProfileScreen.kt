package com.bitirmeprojesi.trainerasistantmobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.health.UserProfile
import com.bitirmeprojesi.trainerasistantmobile.R
import kotlin.math.roundToInt

/**
 * Profil ve turetilmis saglik metrikleri.
 *
 * HICBIR ALAN ZORUNLU DEGIL. Uygulama profil olmadan tam calisiyor; kilo ve boy
 * yalnizca turetilmis metrikleri aciyor. Zorunlu profil ekrani, ilk acilista
 * kullaniciyi kaybetmenin en hizli yolu.
 */
@Composable
fun ProfileScreen(
    profile: UserProfile,
    totalReps: Int,
    activeSeconds: Float,
    onSave: (UserProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    var weight by remember(profile) { mutableStateOf(profile.weightKg?.toString().orEmpty()) }
    var height by remember(profile) { mutableStateOf(profile.heightCm?.toString().orEmpty()) }
    var goal by remember(profile) { mutableStateOf(profile.dailyGoalReps.toString()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )

        OutlinedTextField(
            value = goal,
            onValueChange = { goal = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.profile_daily_goal)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = weight,
                onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(stringResource(R.string.profile_weight)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = height,
                onValueChange = { height = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(stringResource(R.string.profile_height)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        Button(
            onClick = {
                onSave(
                    UserProfile(
                        weightKg = weight.toFloatOrNull(),
                        heightCm = height.toFloatOrNull(),
                        dailyGoalReps = goal.toIntOrNull() ?: UserProfile.DEFAULT_DAILY_GOAL,
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.profile_save))
        }

        val bmi = HealthMetrics.bodyMassIndex(profile.weightKg, profile.heightCm)
        val calories = HealthMetrics.estimatedCalories(profile.weightKg, activeSeconds)
        val volume = HealthMetrics.volumeKg(totalReps, profile.weightKg)

        if (bmi == null && calories == null) {
            Text(
                text = stringResource(R.string.profile_metrics_hint),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }

        bmi?.let {
            MetricCard(
                label = stringResource(R.string.metric_bmi),
                value = String.format(Locale, "%.1f", it),
                // VKI kas ile yagi ayirt edemez ve burasi bir KUVVET uygulamasi:
                // kullanici kas kazandikca VKI'si yukselir. Renkli bir
                // "normal / obez" gostergesi koymak, gelismeyi basarisizlik gibi
                // gosterirdi. Sayiyi veriyoruz, yorumu dayatmiyoruz.
                caveat = stringResource(R.string.metric_bmi_caveat),
            )
        }

        calories?.let {
            MetricCard(
                label = stringResource(R.string.metric_calories),
                // "~" bilincli: MET tabanli tahminin hata payi +/- %40 civari.
                value = "~${it.roundToInt()} kcal",
                caveat = stringResource(R.string.metric_calories_caveat),
            )
        }

        volume?.let {
            MetricCard(
                label = stringResource(R.string.metric_volume),
                value = "${it.roundToInt()} kg",
                // Bu bir tahmin DEGIL: iki olculen sayinin carpimi.
                caveat = stringResource(R.string.metric_volume_note),
            )
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, caveat: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text = value, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(
            text = caveat,
            fontSize = 12.sp,
            color = CAVEAT_COLOR,
        )
    }
}

private val Locale = java.util.Locale.getDefault()
private val CAVEAT_COLOR = Color(0xFF8B95A2)
