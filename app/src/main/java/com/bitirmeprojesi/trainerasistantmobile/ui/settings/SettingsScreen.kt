package com.bitirmeprojesi.trainerasistantmobile.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistant.core.feedback.FeedbackIntensity
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.reminder.rememberNotificationPermissionState
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DashboardViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatar
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimAvatarSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimConfirmDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListGroup
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimListItem
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSheet
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTile
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimStatTone
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimSwitch
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTopBarBack
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.social.PostCard
import com.bitirmeprojesi.trainerasistantmobile.ui.stats.badgeImage
import com.bitirmeprojesi.trainerasistantmobile.ui.states.NotificationPermissionContent
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.Appearance
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.ThemeMode
import com.bitirmeprojesi.trainerasistantmobile.voice.CoachCharacter
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceOption
import com.bitirmeprojesi.trainerasistantmobile.voice.VoiceSettingsStore
import com.bitirmeprojesi.trainerasistantmobile.voice.queryAvailableVoices
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private enum class Page { PROFILE, SETTINGS, EDIT }

/**
 * Avatardan açılan alt sayfa: Profilim (50:2) → çark → Ayarlar (50:235),
 * "Profili düzenle" → düzenleme (50:111). Geri tuşu bir üst sayfaya döner;
 * Profilim'den geri kabukta Bugün'e döner (`MainShell`).
 */
@Composable
fun SettingsScreen(
    onEditGoal: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    onOpenCalibration: () -> Unit = {},
    onOpenMeasurements: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onBack: () -> Unit = {},
    account: AccountViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf(Page.PROFILE) }
    BackHandler(enabled = page != Page.PROFILE) { page = if (page == Page.EDIT) Page.PROFILE else Page.PROFILE }

    when (page) {
        Page.PROFILE -> ProfileContent(
            profileUi(viewModel, account),
            onBack = onBack,
            onSettings = { page = Page.SETTINGS },
            onEdit = { page = Page.EDIT },
            onOpenBadges = onOpenBadges,
            modifier = modifier,
            extra = {
                com.bitirmeprojesi.trainerasistantmobile.ui.rewards.ReferralCard()
                com.bitirmeprojesi.trainerasistantmobile.ui.rewards.NabizPlusCard()
            },
        )
        Page.EDIT -> {
            LaunchedEffect(account.profileSaved) { if (account.profileSaved) page = Page.PROFILE }
            EditProfileContent(
                initialName = account.socialProfile?.displayName.orEmpty(),
                initialUsername = account.socialProfile?.username.orEmpty(),
                state = account.usernameState,
                suggestions = account.suggestions,
                saving = account.savingProfile,
                onUsernameChange = account::checkUsername,
                onSave = account::saveProfile,
                onBack = { page = Page.PROFILE },
                modifier = modifier,
            )
        }
        Page.SETTINGS -> {
            val permission = rememberNotificationPermissionState()
            var askPermission by remember { mutableStateOf(false) }
            var asked by remember { mutableStateOf(false) }
            var passwordSheet by remember { mutableStateOf(false) }
            var voiceSheet by remember { mutableStateOf(false) }
            var themeSheet by remember { mutableStateOf(false) }
            var deleteDialog by remember { mutableStateOf(false) }
            var logoutDialog by remember { mutableStateOf(false) }
            val theme by Appearance.mode.collectAsState()

            SettingsContent(
                SettingsUi(
                    email = viewModel.email,
                    weightKg = viewModel.profile?.weightKg,
                    remindersEnabled = viewModel.remindersEnabled,
                    dailyGoal = viewModel.dailyGoalReps,
                    theme = theme,
                    language = Locale.getDefault().getDisplayLanguage(Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) },
                    error = viewModel.error,
                ),
                onBack = { page = Page.PROFILE },
                onPassword = { account.resetPasswordState(); passwordSheet = true },
                onMeasurements = onOpenMeasurements,
                onCalibration = onOpenCalibration,
                onVoice = { voiceSheet = true },
                onReminders = { enabled ->
                    // Android 13+: izin yoksa alarm kurulur ama bildirim görünmez —
                    // önce neden istendiğini anlatan ekran (Figma 51:2).
                    if (enabled && !permission.granted) askPermission = true
                    viewModel.updateRemindersEnabled(enabled)
                },
                onGoal = onEditGoal,
                onTheme = { themeSheet = true },
                onLanguage = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    } else {
                        Intent(Settings.ACTION_LOCALE_SETTINGS)
                    }
                    runCatching { context.startActivity(intent) }
                },
                onDelete = { account.clearDeleteError(); deleteDialog = true },
                onLogout = { logoutDialog = true },
                onDismissError = viewModel::dismissError,
                modifier = modifier,
            )

            if (askPermission) {
                HacimFullScreenDialog({ askPermission = false }, lightBars = HacimTheme.colors == com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimLightColors) {
                    NotificationPermissionContent(
                        denied = asked && !permission.granted,
                        onAllow = { asked = true; permission.request() },
                        onOpenSettings = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                )
                            }
                        },
                        onLater = { askPermission = false },
                    )
                }
                LaunchedEffect(permission.granted) { if (permission.granted) askPermission = false }
            }
            if (passwordSheet) PasswordSheet(account, onDismiss = { passwordSheet = false })
            if (voiceSheet) VoiceSheet(onDismiss = { voiceSheet = false })
            if (themeSheet) {
                HacimSheet({ themeSheet = false }) {
                    Text("Tema", style = HacimType.h2, color = HacimTheme.colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                        ThemeMode.entries.forEach { m -> HacimChip(m.label, m == theme, { Appearance.set(context, m) }) }
                    }
                    Text("Koyu tema şu an Ayarlar ve temel ekranlarda doğrulandı.", style = HacimType.caption, color = HacimTheme.colors.textSecondary)
                }
            }
            if (deleteDialog) {
                DeleteAccountDialog(
                    account.deleting, account.deleteError,
                    onConfirm = { account.deleteAccount(it, context) }, onDismiss = { deleteDialog = false },
                    requiresPassword = account.hasPassword,
                )
            }
            if (logoutDialog) {
                HacimConfirmDialog(
                    stringResource(R.string.settings_logout_title), stringResource(R.string.settings_logout_message),
                    stringResource(R.string.settings_logout),
                    onConfirm = { logoutDialog = false; viewModel.logout(onLoggedOut) },
                    onDismiss = { logoutDialog = false },
                )
            }
        }
    }
}

// ------------------------------------------------------------------ Profilim (50:2)

data class ProfileUi(
    val displayName: String,
    val username: String?,
    val goal: String?,
    val weekReps: Int,
    val weekDelta: Int?,
    val streak: Int,
    val bestStreak: Int,
    val badgesUnlocked: Int,
    val badgesTotal: Int,
    val badgeImages: List<Int>,
    val posts: List<Post>,
)

@Composable
private fun profileUi(dashboard: DashboardViewModel, account: AccountViewModel): ProfileUi {
    val today = LocalDate.now()
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val days = dashboard.repsByDate
    fun sum(from: LocalDate, to: LocalDate) = days.filterKeys { !it.isBefore(from) && !it.isAfter(to) }.values.sum()
    val active = (days.filterValues { it > 0 }.keys + dashboard.frozenDays).map { it.toEpochDay() }
    val social = account.socialProfile
    return ProfileUi(
        displayName = social?.displayName?.takeIf { it.isNotBlank() } ?: dashboard.email?.substringBefore('@') ?: "Profil",
        username = social?.username?.takeIf { social.socialEnabled },
        goal = dashboard.profile?.goal?.let { stringResource(goalLabel(it)) },
        weekReps = sum(monday, today),
        weekDelta = if (days.isEmpty()) null else sum(monday, today) - sum(monday.minusWeeks(1), today.minusWeeks(1)),
        streak = ProgressStats.currentStreak(activeDays = active, today = today.toEpochDay()),
        bestStreak = ProgressStats.longestStreak(active),
        badgesUnlocked = account.badges.count { it.unlocked },
        badgesTotal = account.badges.size,
        badgeImages = account.badges.filter { it.unlocked }.map { badgeImage(it.id) }.take(4),
        posts = account.myPosts,
    )
}

@Composable
internal fun ProfileContent(
    ui: ProfileUi,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onEdit: () -> Unit,
    onOpenBadges: () -> Unit,
    modifier: Modifier = Modifier,
    /** Rozetlerin altında ek içerik (Nabız+ kartı). Galeri önizlemesi boş verir. */
    extra: @Composable () -> Unit = {},
) {
    val c = HacimTheme.colors
    Column(
        modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = HacimSpacing.sm)) {
            HacimIconButton(HacimIcons.ChevronLeft, "Geri", onBack)
            Spacer(Modifier.weight(1f))
            HacimIconButton(HacimIcons.Settings, "Ayarlar", onSettings)
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
            HacimAvatar(initials(ui.displayName), size = HacimAvatarSize.XL)
            Text(ui.displayName, style = HacimType.h1, color = c.textPrimary, textAlign = TextAlign.Center)
            val sub = listOfNotNull(ui.username?.let { "@$it" }, ui.goal).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = HacimType.bodyM, color = c.textSecondary)
            HacimButton("Profili düzenle", onEdit, Modifier.padding(top = HacimSpacing.sm), style = HacimButtonStyle.Secondary, size = HacimButtonSize.M, icon = HacimIcons.Edit)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HacimStatTile(
                "${ui.weekReps}", "tekrar · bu hafta",
                ui.weekDelta?.let { if (it >= 0) "+$it" else "$it" } ?: "ilk haftan", Modifier.weight(1f),
            )
            HacimStatTile("${ui.streak} gün", "seri", "en iyisi ${ui.bestStreak}", Modifier.weight(1f), tone = HacimStatTone.RewardSubtle)
            HacimStatTile("${ui.badgesUnlocked}", "rozet", if (ui.badgesTotal > 0) "/${ui.badgesTotal}" else "—", Modifier.weight(1f), tone = HacimStatTone.BrandSubtle)
        }
        Row(
            Modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).clickable(onClick = onOpenBadges).padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (ui.badgeImages.isEmpty()) {
                Text("Henüz rozet yok", style = HacimType.bodyM, color = c.textSecondary, modifier = Modifier.weight(1f))
            } else {
                ui.badgeImages.forEach { Image(painterResource(it), null, Modifier.size(52.dp)) }
                Spacer(Modifier.weight(1f))
            }
            Text("Tümünü gör", style = HacimType.bodyMStrong, color = c.textBrand)
        }
        extra()
        Text("Gönderilerim", style = HacimType.h2, color = c.textPrimary)
        if (ui.posts.isEmpty()) {
            Text("Akışta gönderin yok. Sosyal sekmesinden paylaşabilirsin.", style = HacimType.bodyM, color = c.textSecondary)
        }
        ui.posts.forEach { p -> PostCard(p, false, onLike = {}, onOpen = {}, onPlayClip = {}, onOpenAuthor = {}) }
        Spacer(Modifier.navigationBarsPadding().height(HacimSpacing.x3xl))
    }
}

// ------------------------------------------------------------------ Profili düzenle (50:111, 50:176)

@Composable
internal fun EditProfileContent(
    initialName: String,
    initialUsername: String,
    state: UsernameState,
    suggestions: List<String>,
    saving: Boolean,
    onUsernameChange: (String) -> Unit,
    onSave: (username: String, displayName: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding().imePadding()) {
        HacimTopBarBack("Profili düzenle", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HacimSpacing.md)) {
                HacimAvatar(initials(name.ifBlank { "?" }), size = HacimAvatarSize.XL)
                Text("Baş harflerinden oluşur · fotoğraf yüklenmez", style = HacimType.caption, color = c.textSecondary)
            }
            HacimTextField(name, { name = it.take(60) }, "Görünen ad", leadingIcon = HacimIcons.User)
            HacimTextField(
                username, { username = it.trim().lowercase().take(20); onUsernameChange(username) }, "Kullanıcı adı",
                leadingIcon = HacimIcons.User,
                isError = state == UsernameState.TAKEN || state == UsernameState.INVALID,
                helper = when (state) {
                    UsernameState.AVAILABLE -> "✓ Kullanılabilir · 3–20 karakter, harf/rakam/alt çizgi"
                    UsernameState.TAKEN -> "Bu kullanıcı adı alınmış. Öneriler:"
                    UsernameState.INVALID -> "3–20 karakter; yalnız küçük harf, rakam ve alt çizgi"
                    UsernameState.CHECKING -> "Kontrol ediliyor…"
                    UsernameState.IDLE -> "3–20 karakter, harf/rakam/alt çizgi"
                },
            )
            if (state == UsernameState.TAKEN && suggestions.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                    suggestions.forEach { s -> HacimChip(s, false, { username = s; onUsernameChange(s) }) }
                }
            }
        }
        HacimButton(
            "Kaydet", { onSave(username, name) },
            Modifier.fillMaxWidth().padding(HacimSpacing.screen),
            enabled = name.isNotBlank() && state != UsernameState.TAKEN && state != UsernameState.INVALID && state != UsernameState.CHECKING && username.length >= 3,
            loading = saving,
        )
    }
}

// ------------------------------------------------------------------ Ayarlar (50:235, 50:387)

data class SettingsUi(
    val email: String?,
    val weightKg: Float?,
    val remindersEnabled: Boolean,
    val dailyGoal: Int,
    val theme: ThemeMode,
    val language: String,
    val error: String? = null,
)

@Composable
internal fun SettingsContent(
    ui: SettingsUi,
    onBack: () -> Unit,
    onPassword: () -> Unit,
    onMeasurements: () -> Unit,
    onCalibration: () -> Unit,
    onVoice: () -> Unit,
    onReminders: (Boolean) -> Unit,
    onGoal: () -> Unit,
    onTheme: () -> Unit,
    onLanguage: () -> Unit,
    onDelete: () -> Unit,
    onLogout: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = HacimTheme.colors
    Column(modifier.fillMaxSize().background(c.bgCanvas).statusBarsPadding()) {
        HacimTopBarBack("Ayarlar", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = HacimSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            if (ui.error != null) HacimBanner(HacimBannerType.Error, "Bir şey ters gitti", ui.error, onClose = onDismissError)
            HacimListGroup("Hesap") {
                HacimListItem("E-posta", subtitle = ui.email ?: "—", leadingIcon = HacimIcons.Mail)
                HacimListItem("Şifreyi değiştir", leadingIcon = HacimIcons.Lock, onClick = onPassword)
            }
            HacimListGroup("Vücut ve kalibrasyon") {
                HacimListItem(
                    "Kilo", subtitle = "Ölçüm geçmişi", leadingIcon = HacimIcons.Target, onClick = onMeasurements,
                    trailing = { Text(ui.weightKg?.let { "${formatted(it)} kg" } ?: "—", style = HacimType.bodyMStrong, color = c.textBrand) },
                )
                HacimListItem("Vücut ölçüleri", subtitle = "Kilo, bel, kol · geçmiş", leadingIcon = HacimIcons.Edit, onClick = onMeasurements)
                HacimListItem("Kalibrasyon", subtitle = "Eşikler sana göre ayarlı", leadingIcon = HacimIcons.Target, onClick = onCalibration)
            }
            HacimListGroup("Antrenman") {
                HacimListItem("Sesli koç", subtitle = "Karakter, ayrıntı, ses", leadingIcon = HacimIcons.Voice, onClick = onVoice)
                HacimListItem(
                    "Hatırlatmalar", subtitle = "Programındaki saatlerde", leadingIcon = HacimIcons.Bell,
                    onClick = { onReminders(!ui.remindersEnabled) },
                    trailing = { HacimSwitch(ui.remindersEnabled, onReminders) },
                )
                HacimListItem(
                    "Günlük hedef", leadingIcon = HacimIcons.Target, onClick = onGoal,
                    trailing = { Text("${ui.dailyGoal} tekrar", style = HacimType.bodyMStrong, color = c.textBrand) },
                )
            }
            HacimListGroup("Görünüm") {
                HacimListItem("Tema", leadingIcon = HacimIcons.Moon, onClick = onTheme, trailing = { Text(ui.theme.label, style = HacimType.bodyMStrong, color = c.textBrand) })
                HacimListItem("Dil", leadingIcon = HacimIcons.Info, onClick = onLanguage, trailing = { Text(ui.language, style = HacimType.bodyMStrong, color = c.textBrand) })
            }
            HacimListGroup {
                HacimListItem("Hesabı sil", subtitle = "Tüm verilerin kalıcı olarak silinir", leadingIcon = HacimIcons.Trash, onClick = onDelete, destructive = true)
            }
            HacimButton("Çıkış yap", onLogout, Modifier.fillMaxWidth(), style = HacimButtonStyle.Secondary, icon = HacimIcons.Logout)
            Spacer(Modifier.navigationBarsPadding().height(HacimSpacing.x3xl))
        }
    }
}

@Composable
private fun PasswordSheet(account: AccountViewModel, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    HacimSheet(onDismiss) {
        val c = HacimTheme.colors
        Text("Şifreyi değiştir", style = HacimType.h2, color = c.textPrimary)
        if (account.passwordChanged) {
            Text("Şifren değişti. Diğer cihazlardaki oturumlar kapandı.", style = HacimType.bodyM, color = c.textSuccess)
            HacimButton("Tamam", onDismiss, Modifier.fillMaxWidth())
        } else {
            HacimTextField(current, { current = it }, "Mevcut şifre", leadingIcon = HacimIcons.Lock, isPassword = true)
            HacimTextField(
                new, { new = it }, "Yeni şifre", leadingIcon = HacimIcons.Lock, isPassword = true,
                helper = account.passwordError ?: "En az 8 karakter", isError = account.passwordError != null,
            )
            HacimButton("Değiştir", { account.changePassword(current, new) }, Modifier.fillMaxWidth(), enabled = current.isNotEmpty() && new.length >= 8, loading = account.changingPassword)
        }
    }
}

/**
 * Figma `Ayarlar / Hesabı sil` (50:678). Silmeden önce yeniden kimlik doğrulama:
 * şifreli hesapta şifre alanı, Google hesabında Google onayı ([requiresPassword]).
 */
@Composable
internal fun DeleteAccountDialog(
    deleting: Boolean,
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    requiresPassword: Boolean = true,
) {
    val c = HacimTheme.colors
    var password by remember { mutableStateOf("") }
    Dialog(onDismissRequest = { if (!deleting) onDismiss() }) {
        Column(
            Modifier.fillMaxWidth().hacimCard(HacimRadius.x3xl, c.bgSurface).padding(HacimSpacing.x2xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            Text("Hesabın silinsin mi?", style = HacimType.h2, color = c.textPrimary)
            Text("Antrenmanların, gönderilerin ve mesajların kalıcı olarak silinir. Bu işlem geri alınamaz.", style = HacimType.bodyM, color = c.textSecondary)
            if (requiresPassword) {
                HacimTextField(password, { password = it }, "Şifren", leadingIcon = HacimIcons.Lock, isPassword = true, helper = error, isError = error != null)
                HacimButton("Hesabı kalıcı olarak sil", { onConfirm(password) }, Modifier.fillMaxWidth(), style = HacimButtonStyle.Reward, enabled = password.isNotEmpty(), loading = deleting)
            } else {
                Text("Onay için Google hesabını seçmen istenecek.", style = HacimType.caption, color = c.textSecondary)
                if (error != null) Text(error, style = HacimType.caption, color = c.textError)
                HacimButton(
                    "Google ile onayla ve sil", { onConfirm("") }, Modifier.fillMaxWidth(), style = HacimButtonStyle.Reward,
                    loading = deleting, leadingImage = painterResource(R.drawable.ic_google_g),
                )
            }
            HacimButton("Vazgeç", onDismiss, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, enabled = !deleting)
        }
    }
}

/** Sesli koç tercihleri — oturum dışında aynı SharedPreferences'tan (VoiceSettingsStore). */
@Composable
private fun VoiceSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { VoiceSettingsStore(context) }
    var character by remember { mutableStateOf(store.character) }
    var intensity by remember { mutableStateOf(store.intensity) }
    var voices by remember { mutableStateOf<List<VoiceOption>?>(null) }
    var selected by remember { mutableStateOf(store.selectedVoiceName) }
    LaunchedEffect(Unit) { voices = queryAvailableVoices(context) }
    HacimSheet(onDismiss) {
        val c = HacimTheme.colors
        Text(stringResource(R.string.voice_settings_title), style = HacimType.h2, color = c.textPrimary)
        Text(stringResource(R.string.voice_settings_character), style = HacimType.bodyMStrong, color = c.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            CoachCharacter.entries.forEach { ch ->
                HacimChip(stringResource(characterLabelRes(ch)), ch == character, { character = ch; store.character = ch })
            }
        }
        Text(stringResource(characterDescRes(character)), style = HacimType.caption, color = c.textSecondary)
        Text(stringResource(R.string.voice_settings_intensity), style = HacimType.bodyMStrong, color = c.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            FeedbackIntensity.entries.forEach { i ->
                HacimChip(stringResource(intensityLabelRes(i)), i == intensity, { intensity = i; store.intensity = i })
            }
        }
        Text(stringResource(intensityDescRes(intensity)), style = HacimType.caption, color = c.textSecondary)
        Text(stringResource(R.string.voice_settings_system_voice), style = HacimType.bodyMStrong, color = c.textPrimary)
        when (val list = voices) {
            null -> CircularProgressIndicator(Modifier.size(20.dp), color = c.textBrand, strokeWidth = 2.dp)
            else -> if (list.isEmpty()) {
                Text(stringResource(R.string.voice_settings_no_alt_voices), style = HacimType.caption, color = c.textSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
                    VoiceRow(stringResource(R.string.voice_settings_system_voice_default), selected == null) { selected = null; store.selectedVoiceName = null }
                    list.forEach { v -> VoiceRow(v.label, selected == v.name) { selected = v.name; store.selectedVoiceName = v.name } }
                }
            }
        }
    }
}

@Composable
private fun VoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.sm)).clickable(onClick = onClick).padding(vertical = HacimSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = if (selected) HacimType.bodyMStrong else HacimType.bodyM, color = if (selected) c.textPrimary else c.textSecondary, modifier = Modifier.weight(1f))
        if (selected) Icon(HacimIcons.Check, null, Modifier.size(20.dp), tint = c.textBrand)
    }
}

private fun initials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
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

private fun goalLabel(goal: FitnessGoal): Int = when (goal) {
    FitnessGoal.MUSCLE_GAIN -> R.string.goal_muscle_gain
    FitnessGoal.FAT_LOSS_HIIT -> R.string.goal_fat_loss_hiit
    FitnessGoal.FAT_LOSS_CARDIO -> R.string.goal_fat_loss_cardio
    FitnessGoal.FUNCTIONAL -> R.string.goal_functional
}

/** 72 → "72", 72.4 → "72,4". */
internal fun formatted(value: Float): String =
    if (value % 1f == 0f) value.toInt().toString() else String.format(Locale("tr"), "%.1f", value)
