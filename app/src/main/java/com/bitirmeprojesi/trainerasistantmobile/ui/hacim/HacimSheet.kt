package com.bitirmeprojesi.trainerasistantmobile.ui.hacim

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme

/** Figma `BottomSheet`: üstte tutamaç, 32dp üst köşe, 20dp yan boşluk. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HacimSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = HacimTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = c.bgSurface,
        scrimColor = c.bgOverlay.copy(alpha = 0.45f),
        dragHandle = {
            Box(Modifier.padding(top = HacimSpacing.md).width(40.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.borderDefault))
        },
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = HacimSpacing.xl, end = HacimSpacing.xl, top = HacimSpacing.lg, bottom = HacimSpacing.x3xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.lg),
            content = content,
        )
    }
}

/**
 * Figma `Dialog` (24:283): başlık soru, gövde sonucu anlatır, altta birincil + ghost.
 * Yıkıcı eylemde birincil buton eylemi açıkça adlandırır ve mercan olur.
 */
@Composable
fun HacimConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Vazgeç",
    destructive: Boolean = false,
    loading: Boolean = false,
) {
    val c = HacimTheme.colors
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(32.dp), ambientColor = Color(0x1F1B1740), spotColor = Color(0x1F1B1740))
                .clip(RoundedCornerShape(32.dp)).background(c.bgSurface).padding(HacimSpacing.x2xl),
            verticalArrangement = Arrangement.spacedBy(HacimSpacing.md),
        ) {
            androidx.compose.material3.Text(title, style = com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType.h2, color = c.textPrimary)
            androidx.compose.material3.Text(body, style = com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType.bodyM, color = c.textSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
                HacimButton(
                    confirmLabel, onConfirm, Modifier.fillMaxWidth(),
                    style = if (destructive) HacimButtonStyle.Reward else HacimButtonStyle.Primary, loading = loading,
                )
                HacimButton(dismissLabel, onDismiss, Modifier.fillMaxWidth(), style = HacimButtonStyle.Ghost, enabled = !loading)
            }
        }
    }
}

/**
 * Tam ekran diyalog — kenardan kenara çizer, durum/gezinme çubuğu ikonlarını
 * zemine göre açık ya da koyu yapar. İçerik `systemBarsPadding()` ile kendi
 * boşluğunu verir.
 *
 * Varsayılan `Dialog` penceresi sistem çubuklarının arasına sığdırılıyor ve
 * durum çubuğunu gri bir scrim ile boyuyordu; Figma'daki tam ekran akışlar
 * (Özet, Tekrar oynatıcı, Karşılaştırma, Gönderi detayı) ekranın tamamını kullanıyor.
 */
@Composable
fun HacimFullScreenDialog(
    onDismiss: () -> Unit,
    lightBars: Boolean,
    content: @Composable () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = androidx.compose.ui.platform.LocalView.current
        val window = generateSequence(view.parent) { it.parent }
            .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>().firstOrNull()?.window
        androidx.compose.runtime.SideEffect {
            if (window != null) {
                window.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)
                window.setDimAmount(0f)
                // Klavye boşluğunu YALNIZ içerikteki `imePadding()` versin: pencere
                // kendisi de yeniden boyutlanınca yazma kutusu klavye yüksekliğinin
                // iki katı yukarı fırlıyordu (gönderi detayı yorum kutusu).
                @Suppress("DEPRECATION")
                window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                // Kesik (çentik) alanına da çiz: aksi hâlde pencere durum çubuğunun
                // ALTINDAN başlıyor ama içerik tam ekran yüksekliğinde ölçülüyor ve
                // alttaki butonlar ekran dışına taşıyordu.
                run {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        // Varsayılan diyalog penceresi durum+gezinme çubuklarına "sığıyor".
                        fitInsetsTypes = 0
                    }
                }
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = lightBars
                    isAppearanceLightNavigationBars = lightBars
                }
            }
        }
        content()
    }
}
