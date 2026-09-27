package com.bitirmeprojesi.trainerasistantmobile.ui.hacim

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

// ------------------------------------------------------------------ iskelet

/** Hacim ekran iskeleti: canvas zemini + sistem çubuğu boşlukları + zemine uygun çubuk ikon rengi. */
@Composable
fun HacimScreen(modifier: Modifier = Modifier, lightBars: Boolean = HacimTheme.colors == com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimLightColors, content: @Composable ColumnScope.() -> Unit) {
    HacimSystemBars(lightBars)
    Column(
        modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas).statusBarsPadding().navigationBarsPadding(),
        content = content,
    )
}

/**
 * Açık zeminde koyu, koyu zeminde (oturum modu, koyu tema) açık sistem çubuğu ikonları.
 * Ekrandan çıkınca önceki değere döner; henüz taşınmamış koyu Nabız ekranları etkilenmez.
 */
@Composable
fun HacimSystemBars(lightBars: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    if (view.isInEditMode) return
    androidx.compose.runtime.DisposableEffect(lightBars) {
        val window = (view.context as? android.app.Activity)?.window
        val ctrl = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        val prevStatus = ctrl?.isAppearanceLightStatusBars
        val prevNav = ctrl?.isAppearanceLightNavigationBars
        ctrl?.isAppearanceLightStatusBars = lightBars
        ctrl?.isAppearanceLightNavigationBars = lightBars
        onDispose {
            if (prevStatus != null) ctrl.isAppearanceLightStatusBars = prevStatus
            if (prevNav != null) ctrl.isAppearanceLightNavigationBars = prevNav
        }
    }
}

/** Kart yüzeyi (Figma `Elevation/1 Card`). */
fun Modifier.hacimCard(radius: Dp = HacimRadius.xl, color: Color? = null) = this
    .shadow(6.dp, RoundedCornerShape(radius), ambientColor = Color(0x0F1B1740), spotColor = Color(0x0F1B1740))
    .clip(RoundedCornerShape(radius))
    .then(if (color != null) Modifier.background(color) else Modifier)

// ------------------------------------------------------------------ Input

enum class HacimFieldState { Default, Error, Disabled }

/** Figma `Input` (Default/Focus/Filled/Error/Disabled). Odak durumu otomatik. */
@Composable
fun HacimTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = HacimIcons.Mail,
    helper: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val c = HacimTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var reveal by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(HacimRadius.lg)
    val (borderW, borderC) = when {
        isError -> 2.dp to c.borderError
        focused -> 2.dp to c.borderBrand
        else -> 1.dp to c.borderDefault
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs)) {
        Text(label, style = HacimType.caption, color = c.textSecondary)
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .background(if (enabled) c.bgSurface else c.bgSurfaceMuted)
                .border(borderW, borderC, shape)
                .padding(horizontal = HacimSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            if (leadingIcon != null) Icon(leadingIcon, null, Modifier.size(20.dp), tint = if (focused) c.iconBrand else c.iconSecondary)
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = HacimType.bodyL, color = c.textDisabled, maxLines = 1)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = HacimType.bodyL.copy(color = c.textPrimary),
                    cursorBrush = SolidColor(c.bgBrand),
                    interactionSource = interaction,
                    keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
                    visualTransformation = if (isPassword && !reveal) PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (isPassword) Icon(
                HacimIcons.Eye, if (reveal) "Şifreyi gizle" else "Şifreyi göster",
                Modifier.size(20.dp).clickable { reveal = !reveal }, tint = c.iconSecondary,
            )
        }
        if (!helper.isNullOrBlank()) Text(helper, style = HacimType.caption, color = if (isError) c.textError else c.textSecondary)
    }
}

// ------------------------------------------------------------------ Banner

enum class HacimBannerType { Offline, UploadPending, UploadFailed, CoWorkoutInvite, Error, Info }

/** Figma `Banner`. Kalıcı durum bandı. */
@Composable
fun HacimBanner(
    type: HacimBannerType,
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    /** Kapatılabilir bant (ör. davet) için; Figma'da yok, kalıcı bantlarda verilmez. */
    onClose: (() -> Unit)? = null,
) {
    val c = HacimTheme.colors
    val (bg, fg, icon) = when (type) {
        HacimBannerType.Offline -> Triple(c.bgSurfaceMuted, c.iconSecondary, HacimIcons.WifiOff)
        HacimBannerType.UploadPending -> Triple(c.bgBrandSubtle, c.iconBrand, HacimIcons.Refresh)
        HacimBannerType.UploadFailed, HacimBannerType.Error -> Triple(c.bgErrorSubtle, c.textError, HacimIcons.Alert)
        HacimBannerType.CoWorkoutInvite -> Triple(c.bgReward, c.textOnBrand, HacimIcons.Flame)
        HacimBannerType.Info -> Triple(c.bgBrandSubtle, c.iconBrand, HacimIcons.Info)
    }
    val onColor = type == HacimBannerType.CoWorkoutInvite
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(bg).padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = fg)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.x2s)) {
            Text(title, style = HacimType.bodyMStrong, color = if (onColor) c.textOnBrand else c.textPrimary)
            if (body != null) Text(body, style = HacimType.caption, color = if (onColor) c.textOnBrand else c.textSecondary)
        }
        if (actionLabel != null && onAction != null) {
            HacimButton(
                actionLabel, onAction,
                modifier = if (onColor) Modifier.width(120.dp) else Modifier,
                size = HacimButtonSize.M, style = if (onColor) HacimButtonStyle.Secondary else HacimButtonStyle.Primary,
            )
        }
        if (onClose != null) {
            Icon(
                HacimIcons.Close, "Kapat",
                Modifier.size(20.dp).clickable(onClick = onClose),
                tint = if (onColor) c.textOnBrand else c.iconSecondary,
            )
        }
    }
}

// ------------------------------------------------------------------ EmptyState

/** Figma `EmptyState`: tek cümle + tek eylem. 3D illüstrasyon `res/drawable-nodpi/ill3d_*`. */
@Composable
fun HacimEmptyState(
    @DrawableRes illustration: Int,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryAction: Boolean = false,
) {
    val c = HacimTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = HacimSpacing.xl, vertical = HacimSpacing.x2xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        Image(painterResource(illustration), null, Modifier.size(160.dp))
        Text(title, style = HacimType.h3, color = c.textPrimary, textAlign = TextAlign.Center)
        Text(body, style = HacimType.bodyM, color = c.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            HacimButton(actionLabel, onAction, size = HacimButtonSize.M, style = if (secondaryAction) HacimButtonStyle.Secondary else HacimButtonStyle.Primary)
        }
    }
}

// ------------------------------------------------------------------ Chip / Badge / Avatar

@Composable
fun HacimChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dot: Boolean = false) {
    val c = HacimTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(HacimRadius.md))
            .background(if (selected) c.bgInverse else c.bgSurface)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = HacimSpacing.md, vertical = HacimSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
    ) {
        Text(label, style = HacimType.label, color = if (selected) c.textInverse else c.textPrimary)
        if (dot) Box(Modifier.size(6.dp).clip(CircleShape).background(c.bgReward))
    }
}

enum class HacimTone { Brand, Reward, Success, Warning, Error, Neutral, Solid }

@Composable
fun HacimBadge(label: String, tone: HacimTone, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    val (bg, fg) = when (tone) {
        HacimTone.Brand -> c.bgBrandSubtle to c.textBrand
        HacimTone.Reward -> c.bgRewardSubtle to c.textReward
        HacimTone.Success -> c.bgSuccessSubtle to c.textSuccess
        HacimTone.Warning -> c.bgWarningSubtle to c.textWarning
        HacimTone.Error -> c.bgErrorSubtle to c.textError
        HacimTone.Neutral -> c.bgSurfaceMuted to c.textSecondary
        HacimTone.Solid -> c.bgBrand to c.textOnBrand
    }
    Text(
        label, style = HacimType.label, color = fg,
        modifier = modifier.clip(RoundedCornerShape(HacimRadius.sm)).background(bg).padding(horizontal = HacimSpacing.sm, vertical = HacimSpacing.xs),
    )
}

enum class HacimAvatarSize(val dp: Dp, val radius: Dp) { S(32.dp, HacimRadius.sm), M(44.dp, HacimRadius.md), L(64.dp, HacimRadius.lg), XL(96.dp, HacimRadius.x2xl) }

/** Baş harfli avatar — fotoğraf yok (gizlilik). Ring = bugün antrenman yaptı. */
@Composable
fun HacimAvatar(initials: String, modifier: Modifier = Modifier, size: HacimAvatarSize = HacimAvatarSize.M, ring: Boolean = false) {
    val c = HacimTheme.colors
    val style = when (size) { HacimAvatarSize.S -> HacimType.label; HacimAvatarSize.M -> HacimType.bodyMStrong; HacimAvatarSize.L -> HacimType.h3; HacimAvatarSize.XL -> HacimType.h1 }
    Box(
        modifier
            .size(size.dp + if (ring) 6.dp else 0.dp)
            .then(if (ring) Modifier.border(2.5.dp, c.borderReward, RoundedCornerShape(size.radius + 3.dp)) else Modifier)
            .padding(if (ring) 3.dp else 0.dp)
            .clip(RoundedCornerShape(size.radius))
            .background(c.bgBrandSubtle),
        contentAlignment = Alignment.Center,
    ) { Text(initials.take(2).uppercase(), style = style, color = c.textBrand) }
}

// ------------------------------------------------------------------ StatTile / ListItem / Switch

enum class HacimStatTone { Surface, Brand, BrandSubtle, RewardSubtle }

/** Karşılaştırmalı metrik. Delta boş bırakılmaz (design-system §7). */
@Composable
fun HacimStatTile(value: String, label: String, delta: String?, modifier: Modifier = Modifier, tone: HacimStatTone = HacimStatTone.Surface) {
    val c = HacimTheme.colors
    val (bg, fg) = when (tone) {
        HacimStatTone.Surface -> c.bgSurface to c.textPrimary
        HacimStatTone.Brand -> c.bgBrand to c.textOnBrand
        HacimStatTone.BrandSubtle -> c.bgBrandSubtle to c.textBrand
        HacimStatTone.RewardSubtle -> c.bgRewardSubtle to c.textReward
    }
    Column(
        modifier.hacimCard(HacimRadius.lg, bg).padding(horizontal = HacimSpacing.lg, vertical = HacimSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.x2s),
    ) {
        Text(value, style = HacimType.numericM, color = fg, maxLines = 1)
        Text(label, style = HacimType.caption, color = fg.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!delta.isNullOrBlank()) Text(delta, style = HacimType.label, color = if (tone == HacimStatTone.Surface) c.textBrand else fg, maxLines = 1)
    }
}

@Composable
fun HacimListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = HacimTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(c.bgSurface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(HacimSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.md),
    ) {
        if (leadingIcon != null) Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(HacimRadius.md)).background(if (destructive) c.bgErrorSubtle else c.bgBrandSubtle),
            contentAlignment = Alignment.Center,
        ) { Icon(leadingIcon, null, Modifier.size(20.dp), tint = if (destructive) c.textError else c.iconBrand) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HacimSpacing.x2s)) {
            Text(title, style = HacimType.bodyMStrong, color = if (destructive) c.textError else c.textPrimary)
            if (subtitle != null) Text(subtitle, style = HacimType.caption, color = c.textSecondary)
        }
        if (trailing != null) trailing() else if (onClick != null) Icon(HacimIcons.ChevronRight, null, Modifier.size(20.dp), tint = c.iconSecondary)
    }
}

/** Liste grubu: kartlar arası 1dp çizgi, köşeler xl. */
@Composable
fun HacimListGroup(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = HacimTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
        if (title != null) Text(title, style = HacimType.label, color = c.textSecondary)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(HacimRadius.xl)).background(c.borderDefault),
            verticalArrangement = Arrangement.spacedBy(1.dp), content = content,
        )
    }
}

@Composable
fun HacimSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = HacimTheme.colors
    Box(
        Modifier
            .size(52.dp, 32.dp)
            .clip(RoundedCornerShape(HacimRadius.full))
            .background((if (checked) c.bgBrand else c.borderDefault).copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) { Box(Modifier.size(24.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(c.bgSurface)) }
}

// ------------------------------------------------------------------ Progress / Skeleton

/** Figma `ProgressSegment` dizisi: tamam / hatalı / boş. */
@Composable
fun HacimSegments(total: Int, done: Int, modifier: Modifier = Modifier, errors: Set<Int> = emptySet(), onDark: Boolean = false, segment: Dp = 17.dp) {
    val c = HacimTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(total) { i ->
            val color = when {
                i < done && i in errors -> c.bgReward
                i < done -> if (onDark) c.sessionText else c.bgBrand
                else -> if (onDark) c.sessionTrack.copy(alpha = 0.22f) else c.borderDefault
            }
            Box(Modifier.size(segment, 10.dp).clip(RoundedCornerShape(HacimRadius.sm)).background(color))
        }
    }
}

@Composable
fun HacimSkeleton(modifier: Modifier = Modifier, radius: Dp = HacimRadius.sm) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val a by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Box(modifier.alpha(a).clip(RoundedCornerShape(radius)).background(HacimTheme.colors.borderDefault))
}

// ------------------------------------------------------------------ BottomNav

enum class HacimTab(val label: String) { Today("Bugün"), Program("Program"), Workout("Antrenman"), Progress("İlerleme"), Social("Sosyal") }

/** Figma `BottomNav`: 5 sekme, ortada yükseltilmiş Antrenman butonu. */
@Composable
fun HacimBottomNav(selected: HacimTab, onSelect: (HacimTab) -> Unit, socialBadge: Boolean = false, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), ambientColor = Color(0x0F1B1740), spotColor = Color(0x0F1B1740))
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(c.bgSurface)
            .navigationBarsPadding()
            .height(84.dp)
            .padding(start = HacimSpacing.lg, end = HacimSpacing.lg, top = HacimSpacing.xs, bottom = HacimSpacing.xl),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (tab in HacimTab.entries) {
            if (tab == HacimTab.Workout) {
                Box(
                    Modifier
                        .size(60.dp)
                        .shadow(10.dp, RoundedCornerShape(HacimRadius.xl), ambientColor = c.bgBrand, spotColor = c.bgBrand)
                        .clip(RoundedCornerShape(HacimRadius.xl))
                        .background(c.bgBrand)
                        .then(if (selected == tab) Modifier.border(3.dp, c.borderReward, RoundedCornerShape(HacimRadius.xl)) else Modifier)
                        .clickable(role = Role.Tab) { onSelect(tab) },
                    contentAlignment = Alignment.Center,
                ) { Icon(HacimIcons.Dumbbell, tab.label, Modifier.size(26.dp), tint = c.textOnBrand) }
                continue
            }
            val active = selected == tab
            val icon = when (tab) { HacimTab.Today -> HacimIcons.Home; HacimTab.Program -> HacimIcons.Calendar; HacimTab.Progress -> HacimIcons.Chart; else -> HacimIcons.People }
            Column(
                Modifier.width(64.dp).clickable(role = Role.Tab) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HacimSpacing.xs),
            ) {
                Box {
                    Icon(icon, null, Modifier.size(22.dp), tint = if (active) c.iconBrand else c.iconSecondary)
                    if (tab == HacimTab.Social && socialBadge) Box(Modifier.offset(x = 16.dp, y = (-2).dp).size(8.dp).clip(CircleShape).background(c.bgReward))
                }
                Text(tab.label, style = HacimType.label.copy(letterSpacing = HacimType.caption.letterSpacing), color = if (active) c.textBrand else c.textSecondary, maxLines = 1)
            }
        }
    }
}

/** Ekran gövdesi için standart iç boşluk. */
val HacimBodyPadding = PaddingValues(start = HacimSpacing.screen, end = HacimSpacing.screen, top = HacimSpacing.sm, bottom = HacimSpacing.x3xl)
