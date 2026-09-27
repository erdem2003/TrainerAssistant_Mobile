package com.bitirmeprojesi.trainerasistantmobile.ui.hacim

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Figma `03 — Components → Icons` setinin birebir karşılığı: 24dp, 2px çizgi, yuvarlak uçlar.
 * Yol verileri Figma'daki SVG'lerle aynı. Renk çağıran yerde `tint` ile verilir.
 */
object HacimIcons {
    private fun icon(name: String, vararg paths: String): ImageVector = icon(name, 2f, *paths)

    /**
     * Figma büyük boyutta (ör. 56px) ikonu ölçeklerken çizgiyi 2px'te tutuyor; Compose'da
     * vektör çizgisi de ölçeklendiği için büyük kullanımda ayrı, ince bir varyant gerekir:
     * `stroke = 2 * 24 / hedefBoyut`.
     */
    private fun icon(name: String, stroke: Float, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (d in paths) {
            b.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"

    private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float) =
        "M${x + r},${y}h${w - 2 * r}a$r,$r 0 0 1 $r,${r}v${h - 2 * r}a$r,$r 0 0 1 ${-r},${r}h${-(w - 2 * r)}a$r,$r 0 0 1 ${-r},${-r}v${-(h - 2 * r)}a$r,$r 0 0 1 $r,${-r}z"

    val Home = icon("home", "M4 10.5 12 4l8 6.5V20h-5v-6H9v6H4z")
    val Calendar = icon("calendar", rect(4f, 5f, 16f, 15f, 2f), "M4 10h16M9 3v4M15 3v4")
    val Dumbbell = icon("dumbbell", "M3 9v6M6 7v10M18 7v10M21 9v6M6 12h12")
    val Chart = icon("chart", "M5 20V11M12 20V4M19 20v-6")
    val People = icon("people", circle(9f, 8f, 3.5f), "M2.5 20c.6-3.6 3.2-5.5 6.5-5.5s5.9 1.9 6.5 5.5M16 4.8a3.3 3.3 0 0 1 0 6.4M18 14.8c2 .6 3.2 2.4 3.5 5.2")
    val User = icon("user", circle(12f, 8f, 4f), "M4.5 20.5c.8-4 3.8-6 7.5-6s6.7 2 7.5 6")
    val Heart = icon("heart", "M12 20s-7.5-4.6-7.5-10A4.3 4.3 0 0 1 12 7.4 4.3 4.3 0 0 1 19.5 10c0 5.4-7.5 10-7.5 10z")
    val Comment = icon("comment", "M4 5h16v11H9l-5 4z")
    val Share = icon("share", "M12 3v12M7 8l5-5 5 5M5 14v6h14v-6")
    val Send = icon("send", "M4 12 20 4l-5 16-3-7z")
    val Voice = icon("voice", "M4 10v4M8 7v10M12 4v16M16 7v10M20 10v4")
    val VoiceOff = icon("voice-off", "M4 10v4M8 7v10M16 7v10M20 10v4M3 3l18 18")
    val Plus = icon("plus", "M12 5v14M5 12h14")
    val Search = icon("search", circle(11f, 11f, 6.5f), "m16 16 4.5 4.5")
    val Bell = icon("bell", "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20.5a2 2 0 0 0 4 0")
    val Settings = icon("settings", circle(12f, 12f, 3f), "M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1")
    val ChevronLeft = icon("chevron-left", "M15 5l-7 7 7 7")
    val ChevronRight = icon("chevron-right", "M9 5l7 7-7 7")
    val Close = icon("close", "M6 6l12 12M18 6 6 18")
    val Check = icon("check", "M5 12.5l4.5 4.5L19 7")
    val Camera = icon("camera", "M4 8h3.5L9 5.5h6L16.5 8H20v11H4z", circle(12f, 13f, 3.5f))
    val Photo = icon("photo", rect(4f, 5f, 16f, 14f, 2f), circle(9f, 10f, 1.5f), "m4 17 5-4 4 3 3-2 4 3")
    val Play = icon("play", "M8 5v14l11-7z")
    val Pause = icon("pause", "M9 5v14M15 5v14")
    val Drop = icon("drop", "M12 3.5s6 6.4 6 10.5a6 6 0 0 1-12 0c0-4.1 6-10.5 6-10.5z")
    val Moon = icon("moon", "M19 14.5A7.5 7.5 0 0 1 9.5 5a7.5 7.5 0 1 0 9.5 9.5z")
    val Flame = icon("flame", "M12 21c-4 0-6.5-2.6-6.5-6 0-4 3.5-5.5 3.5-10 3 1.5 5 4 5 6.5 1-1 1.5-2 1.5-3.5 2 1.5 3 4 3 7 0 3.4-2.5 6-6.5 6z")
    val Trophy = icon("trophy", "M8 4h8v5a4 4 0 0 1-8 0zM8 6H4.5a3 3 0 0 0 3.5 4M16 6h3.5a3 3 0 0 1-3.5 4M12 13v4M8.5 20h7")
    val Timer = icon("timer", circle(12f, 13f, 7.5f), "M12 13V9M10 2.5h4")
    val Lock = icon("lock", rect(5f, 10.5f, 14f, 10f, 2f), "M8 10.5V8a4 4 0 0 1 8 0v2.5")
    /** 56dp kullanım (izin/durum kartı) — Figma çizgisi 2px kalıyor. */
    val LockLarge = icon("lock-l", 2f * 24f / 56f, rect(5f, 10.5f, 14f, 10f, 2f), "M8 10.5V8a4 4 0 0 1 8 0v2.5")
    val Minus = icon("minus", "M5 12h14")
    val WifiOff = icon("wifi-off", "M3 3l18 18", "M16.7 11.1a10.9 10.9 0 0 1 2.3 1.5", "M5 12.6a10.9 10.9 0 0 1 5.2-2.4", "M10.7 5.1A16 16 0 0 1 22.6 9", "M1.4 9a15.9 15.9 0 0 1 4.7-2.9", "M8.5 16.1a6 6 0 0 1 7 0", "M12 20h.01")
    val Mail = icon("mail", rect(3.5f, 5.5f, 17f, 13f, 2f), "m4 7 8 6 8-6")
    val Eye = icon("eye", "M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z", circle(12f, 12f, 3f))
    val More = icon("more", circle(5.5f, 12f, 1f), circle(12f, 12f, 1f), circle(18.5f, 12f, 1f))
    val Edit = icon("edit", "M4 20h4L19 9l-4-4L4 16z")
    val Trash = icon("trash", "M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13")
    val Refresh = icon("refresh", "M19.5 12a7.5 7.5 0 1 1-2.2-5.3M19.5 4v4.5H15")
    val Alert = icon("alert", "M12 4 2.5 20h19z", "M12 10v4.5M12 17.5v.1")
    val Info = icon("info", circle(12f, 12f, 8.5f), "M12 11v5.5M12 7.5v.1")
    val ArrowRight = icon("arrow-right", "M5 12h14M13 6l6 6-6 6")
    val Logout = icon("logout", "M14 4H5v16h9M10 12h10M16 8l4 4-4 4")
    val Target = icon("target", circle(12f, 12f, 8.5f), circle(12f, 12f, 4.5f), circle(12f, 12f, 0.8f))
    val Replay = icon("replay", "M4.5 12a7.5 7.5 0 1 0 2.2-5.3M4.5 4v4.5H9", "M10.5 9.5v5l4-2.5z")

    /** Beğenilmiş kalp — [Heart] ile aynı yol, dolu. */
    val HeartFilled: ImageVector = ImageVector.Builder("heart-filled", 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathParser().parsePathString("M12 20s-7.5-4.6-7.5-10A4.3 4.3 0 0 1 12 7.4 4.3 4.3 0 0 1 19.5 10c0 5.4-7.5 10-7.5 10z").toNodes(),
        fill = SolidColor(Color.Black),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
