package com.bitirmeprojesi.trainerasistantmobile.ui.hacim

import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.Image
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.widget.ImageView
import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

enum class HacimButtonStyle { Primary, Secondary, Reward, Ghost }
enum class HacimButtonSize { L, M }

/**
 * Figma `Button` (Size × Style × State). Basılınca gölge kalkar ve dolgu %86'ya iner:
 * "basılmış" hissi. Primary ekran başına tek.
 */
@Composable
fun HacimButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HacimButtonStyle = HacimButtonStyle.Primary,
    size: HacimButtonSize = HacimButtonSize.L,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    /** Etiketin SOLUNDA, BOYANMADAN çizilen görsel — marka logoları (Google "G") için. */
    leadingImage: Painter? = null,
) {
    val c = HacimTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(HacimRadius.lg)
    val (bg, fg) = when {
        !enabled -> c.bgSurfaceMuted to c.textDisabled
        style == HacimButtonStyle.Primary -> c.bgBrand to c.textOnBrand
        style == HacimButtonStyle.Secondary -> c.bgSurface to c.textPrimary
        style == HacimButtonStyle.Reward -> c.bgReward to c.textOnBrand
        else -> Color.Transparent to c.textBrand
    }
    val elevated = enabled && !pressed && style != HacimButtonStyle.Ghost
    val glow = if (style == HacimButtonStyle.Primary) c.bgBrand else Color(0xFF1B1740)
    Row(
        modifier = modifier
            .height(if (size == HacimButtonSize.L) 56.dp else 44.dp)
            .then(if (elevated) Modifier.shadow(if (style == HacimButtonStyle.Primary) 10.dp else 4.dp, shape, ambientColor = glow, spotColor = glow) else Modifier)
            .clip(shape)
            .background(if (pressed) bg.copy(alpha = bg.alpha * 0.86f) else bg)
            .then(if (style == HacimButtonStyle.Secondary && enabled) Modifier.border(1.dp, c.borderDefault, shape) else Modifier)
            .then(if (elevated) Modifier.pressableInnerShadow(if (style == HacimButtonStyle.Secondary) 0.08f else 0.25f) else Modifier)
            .clickable(interaction, indication = null, enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (size == HacimButtonSize.L) HacimSpacing.x2xl else HacimSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.5.dp)
        else if (leadingImage != null) Image(leadingImage, null, Modifier.size(20.dp))
        Text(
            label,
            style = if (size == HacimButtonSize.L) HacimType.buttonL else HacimType.bodyMStrong,
            color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (icon != null && !loading) Icon(icon, null, Modifier.size(20.dp), tint = fg)
    }
}

/** Figma `Pressable` efekt stillerinin alt iç gölgesi (3dp koyu şerit). */
private fun Modifier.pressableInnerShadow(alpha: Float) = drawWithContent {
    drawContent()
    val h = 3.dp.toPx()
    drawRect(Color(0xFF0B1270).copy(alpha = alpha), topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
}

enum class HacimIconButtonStyle { Brand, Surface, Ghost }

/** Figma `IconButton`. L = 48dp dokunma hedefi. */
@Composable
fun HacimIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HacimIconButtonStyle = HacimIconButtonStyle.Surface,
    size: Dp = 44.dp,
) {
    val c = HacimTheme.colors
    val shape = RoundedCornerShape(HacimRadius.md)
    val (bg, fg) = when (style) {
        HacimIconButtonStyle.Brand -> c.bgBrand to c.textOnBrand
        HacimIconButtonStyle.Surface -> c.bgSurface to c.iconPrimary
        HacimIconButtonStyle.Ghost -> Color.Transparent to c.iconPrimary
    }
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, Modifier.size(20.dp), tint = fg) }
}

/** Figma `TopBar` Type=Back. */
@Composable
fun HacimTopBarBack(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().height(56.dp).padding(horizontal = HacimSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HacimIconButton(HacimIcons.ChevronLeft, "Geri", onBack)
        Spacer(Modifier.width(HacimSpacing.md))
        Text(title, style = HacimType.h3, color = HacimTheme.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        action?.invoke()
    }
}

/** Figma `TopBar` Type=Large — sekme kökleri: 72dp, H1 başlık, sağda isteğe bağlı eylem. */
@Composable
fun HacimTopBarLarge(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().height(72.dp).padding(horizontal = HacimSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = HacimType.h1, color = HacimTheme.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        action?.invoke()
    }
}

/**
 * Animated WebP oynatıcı — Android 9+ `ImageDecoder` → `AnimatedImageDrawable`.
 * Ek bağımlılık yok. Ekrandan çıkınca animasyon durur.
 */
@Composable
fun AnimatedWebp(@RawRes resId: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val drawable = remember(resId) {
        ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.resources, resId))
    }
    DisposableEffect(drawable) {
        (drawable as? AnimatedImageDrawable)?.apply { repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; start() }
        onDispose { (drawable as? AnimatedImageDrawable)?.stop() }
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                this.contentDescription = contentDescription
                setImageDrawable(drawable)
            }
        },
    )
}
