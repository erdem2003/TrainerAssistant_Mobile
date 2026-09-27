package com.bitirmeprojesi.trainerasistantmobile.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame
import com.bitirmeprojesi.trainerasistant.core.pose.focusLandmarks
import com.bitirmeprojesi.trainerasistant.core.session.RepClip
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseOverlay
import com.bitirmeprojesi.trainerasistantmobile.pose.PoseStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.exercise.formErrorLabel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimChip
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIconButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimFullScreenDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Hatali bir tekrarin iskeletini yavaslatilmis oynatir — Figma
 * `Sonrasi / Tekrar oynatici` (40:239).
 *
 * ★ NEDEN VIDEO DEGIL ISKELET ★
 * Kamera goruntusu HIC SAKLANMIYOR (ne diske ne bellege), yalnizca landmark
 * dizisi tutuluyor (ADR 0002, 0015). Iskelet oynatmak bu yuzden tek secenek
 * degil, tercih edilen secenek: video 15 saniye icin megabaytlar tutardi,
 * iskelet ~250 KB.
 *
 * ★ NEDEN YAVASLATILMIS ★
 * Hata cogu zaman tekrarin dip noktasinda, birkac yuz milisaniyede oluyor.
 * Gercek hizda oynatmak, kullanicinin canli ekranda goremedigi seyi ikinci kez
 * gostermemek olurdu. Varsayilan 0.5×; 1× karsilastirma icin.
 *
 * ★ NEDEN DONGU HALINDE ★
 * Hareket bozuklugu genelde ikinci ya da ucuncu izlemede fark ediliyor.
 */
@Composable
fun RepReplayDialog(
    clip: RepClip,
    /** On kamera icin `true` — canli goruntudeki ayna ile AYNI olmali. */
    mirrorX: Boolean,
    onDismiss: () -> Unit,
    /** Baslikta "Tekrar N · <egzersiz>". Bilinmiyorsa yalnizca "Tekrar N". */
    exerciseTitle: String? = null,
) {
    HacimFullScreenDialog(onDismiss, lightBars = false) {
        RepReplayContent(clip, mirrorX, onDismiss, exerciseTitle)
    }
}

@Composable
internal fun RepReplayContent(
    clip: RepClip,
    mirrorX: Boolean,
    onDismiss: () -> Unit,
    exerciseTitle: String?,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    /** Galeri/önizleme için başlangıç konumu (0..1). */
    startAt: Float = 0f,
) {
    val c = HacimTheme.colors
    val player = rememberReplayPlayer(clip, slowdown = 2f, autoPlay = autoPlay, startAt = startAt)
    Column(
        modifier
            .fillMaxSize()
            .background(SESSION_GRADIENT)
            .systemBarsPadding()
            .padding(horizontal = HacimSpacing.screen),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val title = stringResource(R.string.replay_title_short, clip.repIndex)
                Text(if (exerciseTitle != null) "$title · $exerciseTitle" else title, style = HacimType.h2, color = c.sessionText)
                Text(
                    stringResource(R.string.replay_caption),
                    style = HacimType.caption,
                    color = c.sessionText.copy(alpha = 0.6f),
                )
            }
            HacimIconButton(HacimIcons.Close, stringResource(R.string.replay_close), onDismiss, size = 48.dp)
        }
        Spacer(Modifier.height(30.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(HacimRadius.x3xl))
                .background(c.sessionTrack.copy(alpha = SCENE_ALPHA)),
        ) {
            ReplayScene(player, mirrorX, Modifier.fillMaxWidth().height(330.dp).padding(top = 20.dp))
            clip.errors.firstOrNull()?.let { error ->
                val tenths by remember(player) { derivedStateOf { (player.elapsedSeconds * 10).toInt() } }
                ScenePill(
                    "${formErrorLabel(error.name)} · ${clock(tenths)}",
                    c.bgReward,
                    Modifier.padding(16.dp),
                )
            }
        }
        Spacer(Modifier.height(30.dp))

        ReplayTimeline(player, Modifier.fillMaxWidth().height(40.dp))
        Spacer(Modifier.height(20.dp))

        Row(
            Modifier.fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransportButton(HacimIcons.ChevronLeft, stringResource(R.string.replay_prev_frame), 48.dp, HacimRadius.lg, filled = false) { player.step(-1) }
            TransportButton(
                if (player.playing) HacimIcons.Pause else HacimIcons.Play,
                stringResource(if (player.playing) R.string.replay_pause else R.string.replay_play),
                64.dp, HacimRadius.x2xl, filled = true,
            ) { player.playing = !player.playing }
            TransportButton(HacimIcons.ChevronRight, stringResource(R.string.replay_next_frame), 48.dp, HacimRadius.lg, filled = false) { player.step(1) }
        }
        Spacer(Modifier.height(36.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            HacimChip("0.5×", player.slowdown == 2f, { player.slowdown = 2f })
            HacimChip("1×", player.slowdown == 1f, { player.slowdown = 1f })
        }

        // ★ KIRPILMA SESSIZ GECILMIYOR ★
        // Klibin basi tamponun disinda kaldiysa kullanici hareketin
        // tamamini izledigini sanmamali.
        if (clip.isTruncated) {
            Spacer(Modifier.height(HacimSpacing.lg))
            Text(stringResource(R.string.replay_truncated), style = HacimType.caption, color = c.sessionText.copy(alpha = 0.6f))
        }
    }
}

// ------------------------------------------------------------------ oynatma durumu

/**
 * Oynatma konumu ve hizi. Karsilastirma ekrani iki panelde iki ayri oynatici
 * kullanir; ayni formul iki kez yazilmasin diye burada.
 *
 * ★ KONUM SUREDEN TURUYOR, KARE SAYACINDAN DEGIL ★
 * `while (true) { delay(); index++ }` cihaz yavaslayinca kayardi. Burada her
 * karede gecen GERCEK sure ekleniyor: klip her cihazda ayni surede oynuyor,
 * yalnizca atlanan kare sayisi degisiyor.
 */
@Stable
internal class ReplayPlayer(val clip: RepClip, slowdown: Float, autoPlay: Boolean) {
    /** Tur icindeki konum, 0..1. */
    var position by mutableFloatStateOf(0f)
    var playing by mutableStateOf(autoPlay)
    /** Gercek sureye carpan: 2 = yarim hiz. */
    var slowdown by mutableFloatStateOf(slowdown)

    /**
     * Kareler klibin TAMAMINI kapsayan kutuya kirpilmis halde. Kamera karesinin
     * tamamina sigdirilan iskelet sahnede kucuk kaliyordu; kutu klip boyunca
     * SABIT (kare basina degil), yoksa iskelet her karede zıplardı. Yalnizca
     * cerceveleme — koordinatlar arasi oran degismiyor.
     */
    private val frames: List<PoseFrame> = framed(clip.frames)

    private val frameCount get() = frames.size

    /** Gercek sure bilinmiyorsa (tek kare) sabit bir sureye dusuluyor. */
    val playbackMillis: Float
        get() {
            val real = clip.durationSeconds
            return if (real <= 0f) FALLBACK_MILLIS else (real * 1000f * slowdown).coerceAtLeast(FALLBACK_MILLIS)
        }

    /** Tekrarin basindan beri gecen GERCEK sure (yavaslatma haric). */
    val elapsedSeconds: Float get() = position * clip.durationSeconds

    val frame: PoseFrame
        get() = if (frameCount == 0) PoseFrame.EMPTY
        else frames[(position * frameCount).toInt().coerceIn(0, frameCount - 1)]

    /** Bir kare ileri/geri — oynatmayi durdurur, yoksa adim gorulmez. */
    fun step(delta: Int) {
        if (frameCount == 0) return
        playing = false
        val index = ((position * frameCount).toInt() + delta).mod(frameCount)
        position = (index + 0.5f) / frameCount
    }

    val highlight: Set<LandmarkType> = clip.errors.flatMap { it.focusLandmarks }.toSet()
}

private fun framed(frames: List<PoseFrame>): List<PoseFrame> {
    val points = frames.flatMap { it.landmarks.values }
    if (points.isEmpty()) return frames
    val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
    val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
    val pad = maxOf(maxX - minX, maxY - minY) * FRAME_PAD
    val left = minX - pad; val top = minY - pad
    val w = (maxX - minX + 2 * pad).roundToInt().coerceAtLeast(1)
    val h = (maxY - minY + 2 * pad).roundToInt().coerceAtLeast(1)
    return frames.map { f ->
        f.copy(
            landmarks = f.landmarks.mapValues { (_, l) -> l.copy(x = l.x - left, y = l.y - top) },
            imageWidth = w,
            imageHeight = h,
        )
    }
}

@Composable
internal fun rememberReplayPlayer(clip: RepClip, slowdown: Float = SLOWDOWN, autoPlay: Boolean = true, startAt: Float = 0f): ReplayPlayer {
    val player = remember(clip) { ReplayPlayer(clip, slowdown, autoPlay).also { it.position = startAt } }
    LaunchedEffect(player, player.playing) {
        if (!player.playing) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val dtMillis = (now - last) / 1_000_000f
                last = now
                player.position = (player.position + dtMillis / player.playbackMillis) % 1f
            }
        }
    }
    return player
}

/** Iskelet sahnesi. Kare okumasi cizim asamasinda — composable agaci her karede yeniden olusmuyor. */
@Composable
internal fun ReplayScene(player: ReplayPlayer, mirrorX: Boolean, modifier: Modifier = Modifier) {
    PoseOverlay(
        frame = { player.frame },
        mirrorX = mirrorX,
        highlight = player.highlight,
        style = PoseStyle.Replay,
        modifier = modifier,
    )
}

// ------------------------------------------------------------------ parcalar

@Composable
internal fun ScenePill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(color)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) { Text(text, style = HacimType.label, color = HacimTheme.colors.textOnBrand) }
}

/**
 * Zaman cizgisi. Surukleme/dokunma oynatmayi durdurur ve konumu atar —
 * oynarken surukleme konumu hemen ezilirdi.
 */
@Composable
private fun ReplayTimeline(player: ReplayPlayer, modifier: Modifier = Modifier) {
    val c = HacimTheme.colors
    fun seek(x: Float, width: Int) {
        player.playing = false
        player.position = (x / width).coerceIn(0f, 0.999f)
    }
    Canvas(
        modifier
            .pointerInput(player) { detectTapGestures { seek(it.x, size.width) } }
            .pointerInput(player) { detectHorizontalDragGestures { change, _ -> seek(change.position.x, size.width) } },
    ) {
        val y = size.height / 2
        val track = 4.dp.toPx()
        val x = size.width * player.position
        drawLine(c.sessionTrack.copy(alpha = 0.2f), Offset(0f, y), Offset(size.width, y), track, StrokeCap.Round)
        drawLine(c.sessionTrack, Offset(0f, y), Offset(x, y), track, StrokeCap.Round)
        drawCircle(c.sessionTrack, 9.dp.toPx(), Offset(x.coerceIn(9.dp.toPx(), size.width - 9.dp.toPx()), y))
    }
}

@Composable
private fun TransportButton(icon: ImageVector, description: String, size: Dp, radius: Dp, filled: Boolean, onClick: () -> Unit) {
    val c = HacimTheme.colors
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(if (filled) c.sessionText else c.sessionTrack.copy(alpha = 0.15f))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(24.dp), tint = if (filled) c.sessionBg else c.sessionText) }
}

/** `0:01.2` — dakika:saniye.onda. */
private fun clock(tenths: Int): String =
    String.format(Locale.ROOT, "%d:%02d.%d", tenths / 600, (tenths / 10) % 60, tenths % 10)

/** Figma oturum-sonrasi zemini: #2A2740 -> session/bg. */
internal val SESSION_GRADIENT = Brush.verticalGradient(listOf(Color(0xFF2A2740), Color(0xFF0E0C18)))

/** Iskelet sahnesinin zemini — session/track (beyaz) bu opaklikta. */
internal const val SCENE_ALPHA = 0.08f

/**
 * Karsilastirmanin varsayilan yavaslatmasi. 3x: 2 saniyelik bir sinav tekrari
 * 6 saniyede oynuyor — iki paneli ayni anda izlerken tek panelden yavas olmali.
 */
private const val SLOWDOWN = 3f

/** Kirpma kutusuna eklenen pay, kutunun uzun kenarina oranla. */
private const val FRAME_PAD = 0.08f

/** Sure olculemediginde kullanilan oynatma suresi. */
private const val FALLBACK_MILLIS = 1500f
