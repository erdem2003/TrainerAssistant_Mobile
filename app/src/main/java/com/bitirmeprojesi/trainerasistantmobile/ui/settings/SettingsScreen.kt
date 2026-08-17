package com.bitirmeprojesi.trainerasistantmobile.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.InfoCard
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ScreenHeader
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.SectionTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ValueRow
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates
import java.util.Locale

/**
 * Ayarlar sekmesi.
 *
 * VUCUT BILGILERI SIMDILIK SALT OKUNUR. Duzenlenebilir olmasi icin cetvel/tekerlek
 * secicileri olan bir profil duzenleme akisi gerekiyor; onboarding'de bu bilesenler
 * var ([com.bitirmeprojesi.trainerasistantmobile.ui.onboarding]) ama oradaki akis
 * "ilk kurulum" icin yazilmis, tek alani degistirmek icin degil. Yarim bir metin
 * alani koymak yerine deger gosteriliyor — kullanici en azindan ne kaydettigini
 * goruyor.
 *
 * GUNLUK HEDEF ISE DUZENLENEBILIR cunku bileseni (artir/azalt diyalogu) zaten var
 * ve ana ekranda kullaniliyor.
 */
@Composable
fun SettingsScreen(
    onEditGoal: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
) {
    var logoutDialog by remember { mutableStateOf(false) }
    val profile = viewModel.profile
    val unset = stringResource(R.string.value_unset)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FigmaDimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(28.dp))
        ScreenHeader(title = stringResource(R.string.tab_settings))

        Spacer(Modifier.height(22.dp))
        SectionTitle(stringResource(R.string.settings_account))
        Spacer(Modifier.height(10.dp))
        InfoCard {
            ValueRow(
                label = stringResource(R.string.settings_email),
                value = viewModel.email ?: unset,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle(stringResource(R.string.settings_training))
        Spacer(Modifier.height(10.dp))
        InfoCard {
            ValueRow(
                label = stringResource(R.string.profile_daily_goal),
                value = stringResource(R.string.unit_reps_per_day, viewModel.dailyGoalReps),
                hint = stringResource(R.string.settings_edit_hint),
                onClick = onEditGoal,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle(stringResource(R.string.settings_body))
        Spacer(Modifier.height(10.dp))
        InfoCard {
            ValueRow(
                label = stringResource(R.string.settings_sex),
                value = profile?.sex?.let { stringResource(sexLabel(it)) } ?: unset,
            )
            ValueRow(
                label = stringResource(R.string.settings_age),
                value = profile?.age?.let { stringResource(R.string.unit_years, it) } ?: unset,
            )
            ValueRow(
                label = stringResource(R.string.profile_weight),
                value = profile?.weightKg?.let { formatted(it) } ?: unset,
            )
            ValueRow(
                label = stringResource(R.string.profile_height),
                value = profile?.heightCm?.let { formatted(it) } ?: unset,
            )
            ValueRow(
                label = stringResource(R.string.settings_goal),
                value = profile?.goal?.let { stringResource(goalLabel(it)) } ?: unset,
            )
        }

        Spacer(Modifier.height(28.dp))
        LogoutButton(onClick = { logoutDialog = true })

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

    if (logoutDialog) {
        ConfirmDialog(
            title = stringResource(R.string.settings_logout_title),
            message = stringResource(R.string.settings_logout_message),
            confirmLabel = stringResource(R.string.settings_logout),
            onConfirm = {
                logoutDialog = false
                viewModel.logout(onLoggedOut)
            },
            onDismiss = { logoutDialog = false },
        )
    }
}

/**
 * Cikis dugmesi.
 *
 * VURGU RENGI DEGIL HATA RENGI: vurgu ([FigmaColors.Accent]) bu uygulamada
 * "devam et / basla" demek. Cikisi ayni renge boyamak, en cok tiklanan eylemle
 * en az tiklanmasi gereken eylemi ayni gorunume sokardi.
 */
@Composable
private fun LogoutButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(FigmaColors.Surface)
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.settings_logout),
            color = FigmaColors.Error,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
        )
    }
}

/**
 * Onay diyalogu.
 *
 * Material3'un `AlertDialog`'u yerine elle cizildi: `DailyGoalDialog` da boyle ve
 * ikisi ayni akista yan yana aciliyor. Biri Material varsayilanlariyla, digeri
 * uygulamanin renkleriyle gorunse tasarim iki parcaya bolunurdu.
 */
@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(FigmaColors.Surface)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                color = FigmaColors.Muted,
                fontFamily = MontserratAlternates,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DialogAction(
                    label = stringResource(R.string.action_cancel),
                    textColor = FigmaColors.OnDark,
                    background = FigmaColors.Dark,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                DialogAction(
                    label = confirmLabel,
                    textColor = FigmaColors.Background,
                    background = FigmaColors.Error,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DialogAction(
    label: String,
    textColor: androidx.compose.ui.graphics.Color,
    background: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontFamily = MontserratAlternates,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

private fun sexLabel(sex: Sex): Int = when (sex) {
    Sex.FEMALE -> R.string.sex_female
    Sex.MALE -> R.string.sex_male
    Sex.UNSPECIFIED -> R.string.sex_unspecified
}

private fun goalLabel(goal: FitnessGoal): Int = when (goal) {
    FitnessGoal.MUSCLE_GAIN -> R.string.goal_muscle_gain
    FitnessGoal.FAT_LOSS_HIIT -> R.string.goal_fat_loss_hiit
    FitnessGoal.FAT_LOSS_CARDIO -> R.string.goal_fat_loss_cardio
    FitnessGoal.FUNCTIONAL -> R.string.goal_functional
}

/**
 * Olcu bicimi.
 *
 * BIRIM ETIKETI BURADA YOK, etiket satirinda var (`profile_weight` = "Kilo (kg)").
 * Iki yere birden yazmak "Kilo (kg)  72 kg" gibi bir satir uretirdi.
 *
 * Tam sayiysa ondalik gosterilmiyor: 72 kg "72,0 kg" olarak yazilmamali.
 */
private fun formatted(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", value)
