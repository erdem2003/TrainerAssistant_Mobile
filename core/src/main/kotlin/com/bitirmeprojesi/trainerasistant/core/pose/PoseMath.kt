package com.bitirmeprojesi.trainerasistant.core.pose

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Pose geometrisinin temel islemleri.
 *
 * TEK DOGRULUK KAYNAGI: `.claude/skills/pose-math/SKILL.md`
 * Buradaki her formulun `references/test-vectors.md` icinde sayisal karsiligi var.
 * Formul degisecekse once o dokuman, sonra buradaki kod, sonra Python tarafi.
 *
 * KOORDINAT SISTEMI: y ASAGI dogru artar (goruntu koordinati).
 * "Kalca dizin ustunde" -> `hip.y < knee.y`. Bu ters gelen mantik en sik hata kaynagi.
 */

/** x/y tasiyan her sey. [Landmark] bunu uygular; testler kendi sade tipini kullanabilir. */
interface Point2D {
    val x: Float
    val y: Float
}

private const val RAD_TO_DEG = 180.0 / Math.PI

/**
 * B noktasindaki aci. Sonuc [0, 180] derece.
 *
 * NEDEN atan2, NEDEN acos DEGIL:
 * `acos(dot / (|v1|*|v2|))` matematiksel olarak dogru ama 0 ve 180 derece
 * civarinda bolme sonucu kayan nokta hatasiyla [-1, 1] araligi disina cikip
 * NaN uretir. Kol tam duzken (180 derece) tam olarak oraya dusuyoruz — yani
 * en cok ihtiyac duydugumuz yerde patliyor. atan2 her aralikta kararli.
 */
fun angleAt(a: Point2D, b: Point2D, c: Point2D): Float {
    val v1x = a.x - b.x
    val v1y = a.y - b.y
    val v2x = c.x - b.x
    val v2y = c.y - b.y

    val cross = v1x * v2y - v1y * v2x
    val dot = v1x * v2x + v1y * v2y

    return (atan2(abs(cross).toDouble(), dot.toDouble()) * RAD_TO_DEG).toFloat()
}

/**
 * P->Q vektorunun DIKEY eksenle acisi. [0, 180] derece.
 * 0 = tam dikey, 90 = tam yatay.
 *
 * Mutlak deger aliniyor: saga mi sola mi egildigi bu projede onemli degil.
 * Gerekirse isaret korunur ve feature adinda belirtilir.
 */
fun angleToVertical(p: Point2D, q: Point2D): Float {
    val dx = q.x - p.x
    val dy = q.y - p.y
    return (abs(atan2(dx.toDouble(), dy.toDouble())) * RAD_TO_DEG).toFloat()
}

/**
 * P->Q vektorunun YATAY eksenle acisi. [0, 180] derece.
 * 0 = tam yatay, 90 = tam dikey.
 */
fun angleToHorizontal(p: Point2D, q: Point2D): Float {
    val dx = q.x - p.x
    val dy = q.y - p.y
    return (abs(atan2(dy.toDouble(), dx.toDouble())) * RAD_TO_DEG).toFloat()
}

/** Iki nokta arasi oklid mesafesi. */
fun distance(p: Point2D, q: Point2D): Float {
    val dx = q.x - p.x
    val dy = q.y - p.y
    return sqrt(dx * dx + dy * dy)
}
