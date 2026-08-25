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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bitirmeprojesi.trainerasistant.core.feedback.FeedbackIntensity
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.reminder.rememberNotificationPermissionState
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.InfoCard
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ScreenHeader
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.SectionTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.ValueRow
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import com.bitirmeprojesi.trainerasistantmobile.voice.CoachCharacter
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceOption
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceSettingsStore
import com.bitirmeprojesi.trainerasistantmobile.voice.queryAvailableVoices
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
    onOpenCalibration: () -> Unit = {},
    onOpenMeasurements: () -> Unit = {},
) {
    var logoutDialog by remember { mutableStateOf(false) }
    val profile = viewModel.profile
    val unset = stringResource(R.string.value_unset)
    val notificationPermission = rememberNotificationPermissionState()

    // Faz 13 — sesli kocluk tercihleri. VoiceCoach BURADA YOK (aktif oturum
    // yok); dogrudan ayni SharedPreferences kaynagindan (VoiceSettingsStore)
    // okunup yaziliyor. Degisiklik bir sonraki antrenman oturumunda uygulanir
    // (bkz. VoiceSettingsStore KDoc).
    val context = LocalContext.current
    val voiceSettings = remember { VoiceSettingsStore(context) }
    var coachCharacter by remember { mutableStateOf(voiceSettings.character) }
    var feedbackIntensity by remember { mutableStateOf(voiceSettings.intensity) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NabizDimens.ScreenPadding),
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
        SectionTitle("Bildirimler")
        Spacer(Modifier.height(10.dp))
        InfoCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Antrenman hatırlatmaları",
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                )
                Switch(
                    checked = viewModel.remindersEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.updateRemindersEnabled(enabled)
                        // Android 13+: alarm dogru kurulur ama bildirim izni
                        // yoksa hic gorunmez. Anahtar acilirken bir kez sorulur.
                        if (enabled && !notificationPermission.granted) {
                            notificationPermission.request()
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = NabizColors.Accent,
                        checkedThumbColor = NabizColors.Background,
                    ),
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle(stringResource(R.string.voice_settings_title))
        Spacer(Modifier.height(10.dp))
        InfoCard {
            Text(
                stringResource(R.string.voice_settings_character),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoachCharacter.entries.forEach { character ->
                    SettingsChip(
                        label = stringResource(characterLabelRes(character)),
                        selected = character == coachCharacter,
                        onClick = {
                            coachCharacter = character
                            voiceSettings.character = character
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                stringResource(characterDescRes(coachCharacter)),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.voice_settings_intensity),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedbackIntensity.entries.forEach { intensity ->
                    SettingsChip(
                        label = stringResource(intensityLabelRes(intensity)),
                        selected = intensity == feedbackIntensity,
                        onClick = {
                            feedbackIntensity = intensity
                            voiceSettings.intensity = intensity
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                stringResource(intensityDescRes(feedbackIntensity)),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.voice_settings_system_voice),
                color = NabizColors.OnDark,
                fontFamily = NabizBody,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(10.dp))
            SystemVoicePicker(voiceSettings = voiceSettings)
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Ölçüm ve kalibrasyon")
        Spacer(Modifier.height(10.dp))
        InfoCard {
            ValueRow(
                label = "Vücut ölçüsü geçmişi",
                value = "",
                hint = "Görüntüle",
                onClick = onOpenMeasurements,
            )
            ValueRow(
                label = "Kalibrasyon",
                value = "",
                hint = "Görüntüle",
                onClick = onOpenCalibration,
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
                color = NabizColors.Error,
                fontFamily = NabizBody,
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
 * VURGU RENGI DEGIL HATA RENGI: vurgu ([NabizColors.Accent]) bu uygulamada
 * "devam et / basla" demek. Cikisi ayni renge boyamak, en cok tiklanan eylemle
 * en az tiklanmasi gereken eylemi ayni gorunume sokardi.
 */
@Composable
private fun LogoutButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NabizDimens.CardRadius))
            .background(NabizColors.Card)
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.settings_logout),
            color = NabizColors.Error,
            fontFamily = NabizBody,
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
                .background(NabizColors.Card)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                color = NabizColors.OnDark,
                fontFamily = NabizDisplay,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                color = NabizColors.Muted,
                fontFamily = NabizBody,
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
                    textColor = NabizColors.OnDark,
                    background = NabizColors.NavBackground,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                DialogAction(
                    label = confirmLabel,
                    textColor = NabizColors.Background,
                    background = NabizColors.Error,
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
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
        )
    }
}

/**
 * Secim cipi — [DailyGoalDialog]'daki `PresetChip` ile AYNI gorsel dilde
 * (secili: lime dolgu, koyu metin; degil: kart zemin, soluk metin) ama burada
 * ozel tutuldu: o dosyanin `private` fonksiyonu disariya acilmiyor ve ikinci
 * bir kopya yerine kucuk, tek-amacli bir bilesen yazmak daha basit.
 */
@Composable
private fun SettingsChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NabizColors.Accent else NabizColors.NavBackground)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) NabizColors.Background else NabizColors.Muted,
            fontFamily = NabizBody,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
        )
    }
}

/**
 * Sistem sesi listesi — ASENKRON yukleniyor (bkz. `queryAvailableVoices`).
 *
 * Bos durumda ("bu cihazda baska ses yok") kullanicinin ozelligin bozuk
 * oldugunu sanmamasi icin acikca bir mesaj gosteriliyor — sessiz bos alan
 * "yukleniyor mu, hic mi yok" belirsizligi birakirdi.
 */
@Composable
private fun SystemVoicePicker(voiceSettings: VoiceSettingsStore) {
    val context = LocalContext.current
    var voices by remember { mutableStateOf<List<VoiceOption>?>(null) }
    var selected by remember { mutableStateOf(voiceSettings.selectedVoiceName) }

    LaunchedEffect(Unit) {
        voices = queryAvailableVoices(context)
    }

    when (val list = voices) {
        null -> CircularProgressIndicator(
            color = NabizColors.Accent,
            strokeWidth = 2.dp,
            modifier = Modifier.size(20.dp),
        )

        else -> if (list.isEmpty()) {
            Text(
                stringResource(R.string.voice_settings_no_alt_voices),
                color = NabizColors.Muted,
                fontFamily = NabizBody,
                fontSize = 12.sp,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VoiceRow(
                    label = stringResource(R.string.voice_settings_system_voice_default),
                    selected = selected == null,
                    onClick = {
                        selected = null
                        voiceSettings.selectedVoiceName = null
                    },
                )
                list.forEach { voice ->
                    VoiceRow(
                        label = voice.label,
                        selected = selected == voice.name,
                        onClick = {
                            selected = voice.name
                            voiceSettings.selectedVoiceName = voice.name
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (selected) NabizColors.OnDark else NabizColors.Muted,
            fontFamily = NabizBody,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 13.sp,
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(NabizColors.Accent),
            )
        }
    }
}

private fun characterLabelRes(character: CoachCharacter): Int = when (character) {
    CoachCharacter.STERN -> R.string.voice_character_stern
    CoachCharacter.NORMAL -> R.string.voice_character_normal
    CoachCharacter.CALM -> R.string.voice_character_calm
}

private fun characterDescRes(character: CoachCharacter): Int = when (character) {
    CoachCharacter.STERN -> R.string.voice_character_stern_desc
    CoachCharacter.NORMAL -> R.string.voice_character_normal_desc
    CoachCharacter.CALM -> R.string.voice_character_calm_desc
}

private fun intensityLabelRes(intensity: FeedbackIntensity): Int = when (intensity) {
    FeedbackIntensity.MINIMAL -> R.string.voice_intensity_minimal
    FeedbackIntensity.NORMAL -> R.string.voice_intensity_normal
    FeedbackIntensity.DETAILED -> R.string.voice_intensity_detailed
}

private fun intensityDescRes(intensity: FeedbackIntensity): Int = when (intensity) {
    FeedbackIntensity.MINIMAL -> R.string.voice_intensity_minimal_desc
    FeedbackIntensity.NORMAL -> R.string.voice_intensity_normal_desc
    FeedbackIntensity.DETAILED -> R.string.voice_intensity_detailed_desc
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
