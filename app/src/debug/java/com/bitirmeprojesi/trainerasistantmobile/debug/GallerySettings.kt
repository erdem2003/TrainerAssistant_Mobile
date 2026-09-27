package com.bitirmeprojesi.trainerasistantmobile.debug

import androidx.compose.runtime.Composable
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.CalibrationContent
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.DeleteAccountDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.EditProfileContent
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.MeasurementsContent
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.ProfileContent
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.ProfileUi
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.SettingsContent
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.SettingsUi
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.UsernameState
import com.bitirmeprojesi.trainerasistantmobile.ui.states.NotificationPermissionContent
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.ThemeMode
import java.time.LocalDate
import java.time.ZoneId

private val s0: () -> Unit = {}
private val NOW = System.currentTimeMillis()

private val MY_POST = Post(
    "p1", "me", "denizk", "Deniz Kaya", "denizk", "MOTIVATION", null, "Dün yapamadığın tekrar, bugünün ısınması.",
    null, null, null, null, null, false, 8, 1, false, false, NOW - 3L * 86_400_000,
)

private val PROFILE = ProfileUi(
    "Deniz Kaya", "denizk", "Kas ve güç", 142, 18, 5, 9, 6, 14,
    listOf(R.drawable.ill3d_medal, R.drawable.ill3d_trophy, R.drawable.ill3d_calendar, R.drawable.ill3d_bubble), listOf(MY_POST),
)

private val SETTINGS = SettingsUi("deniz@ornek.com", 72f, true, 80, ThemeMode.SYSTEM, "Türkçe")

@Composable
private fun Settings() = SettingsContent(SETTINGS, s0, s0, s0, s0, s0, {}, s0, s0, s0, s0, s0, s0)

private fun day(daysAgo: Long) = LocalDate.of(2026, 9, 23).minusDays(daysAgo).toString()
private val MEASURES = listOf(
    MeasurementDto(day(56), 74.1f, null, null), MeasurementDto(day(42), 73.9f, null, null), MeasurementDto(day(35), 73.4f, null, null),
    MeasurementDto(day(28), 73.4f, null, null), MeasurementDto(day(14), 72.8f, null, null), MeasurementDto(day(7), 72.6f, null, null),
    MeasurementDto(day(0), 72.0f, null, null),
)

private fun cal(id: String, month: Int, d: Int) =
    CalibrationDto(id, 3, emptyMap(), LocalDate.of(2026, month, d).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())

/** `12 — Profil & Ayarlar` ve `13 — İzinler` */
internal val SETTINGS_SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    "set_profile" to { ProfileContent(PROFILE, s0, s0, s0, s0) },                                                          // 50:2
    "set_edit" to { EditProfileContent("Deniz Kaya", "denizk", UsernameState.AVAILABLE, emptyList(), false, {}, { _, _ -> }, s0) }, // 50:111
    "set_taken" to { EditProfileContent("Deniz Kaya", "mert", UsernameState.TAKEN, listOf("mert_27", "merts", "mertfit"), false, {}, { _, _ -> }, s0) }, // 50:176
    "set_settings" to { Settings() },                                                                                       // 50:235
    "set_settings_dark" to { HacimTheme(darkTheme = true) { Settings() } },                                               // 50:387
    "set_body" to { MeasurementsContent(MEASURES, 178f, false, null, s0, s0, s0, today = LocalDate.of(2026, 9, 23)) },     // 50:531
    "set_calibration" to { CalibrationContent(listOf(cal("push_up", 9, 12), cal("squat", 9, 3)), false, null, s0, {}, s0) }, // 50:600
    "set_delete" to { Settings(); DeleteAccountDialog(false, null, {}, s0) },                                              // 50:678
    "perm_ask" to { NotificationPermissionContent(false, s0, s0, s0) },                                                     // 51:2
    "perm_denied" to { NotificationPermissionContent(true, s0, s0, s0) },                                                   // 51:29
)
