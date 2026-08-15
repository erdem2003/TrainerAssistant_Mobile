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
 * P->Q vektorunun DIKEY eksenle acisi. **[0, 90] derece.**
 * 0 = tam dikey, 90 = tam yatay.
 *
 * YONSUZ: vektorun hangi ucundan bakildigi sonucu degistirmez. Bir EKSENE gore
 * aci sorulurken istenen budur — govde "yatay" ise sola da baksa saga da baksa
 * yataydir.
 */
fun angleToVertical(p: Point2D, q: Point2D): Float {
    val dx = q.x - p.x
    val dy = q.y - p.y
    return fold(abs(atan2(dx.toDouble(), dy.toDouble())) * RAD_TO_DEG)
}

/**
 * P->Q vektorunun YATAY eksenle acisi. **[0, 90] derece.**
 * 0 = tam yatay, 90 = tam dikey.
 */
fun angleToHorizontal(p: Point2D, q: Point2D): Float {
    val dx = q.x - p.x
    val dy = q.y - p.y
    return fold(abs(atan2(dy.toDouble(), dx.toDouble())) * RAD_TO_DEG)
}

/**
 * [0, 180] araligini [0, 90]'a katlar.
 *
 * NEDEN GEREKLI — BU BIR HATA DUZELTMESIDIR:
 * Eski surum yalnizca `abs` aliyor ve [0, 180] donuyordu. `abs` YUKARI/ASAGI
 * ayrimini siler ama SAG/SOL ayrimini SILMEZ:
 *
 *   omuz(400, 200) -> ayak(50, 210)   saga uzanan govde  ->   1.6°   dogru
 *   omuz(50, 200)  -> ayak(400, 210)  sola uzanan govde  -> 178.4°   YANLIS
 *
 * Ikisi de yatay bir govde. Kullanici kameraya gore ters yone donunce
 * `torso_inclination` ~180 cikiyor, `SetupConfig.maxTorsoInclination = 35`
 * kapisina takiliyor ve kurulum dogrulayici sinavi hic baslatmiyordu. Offline
 * etiketleyici de ayni sebeple 78 kaydin butun karelerini `NOT_PUSHUP` saydi —
 * veri setinde tek bir TOP/BOTTOM ornegi olusmadi.
 *
 * NEDEN FARK EDILMEDI:
 * Hem spec vektorleri (V1-V4, H1-H3) hem birim testler yalnizca saga uzanan
 * (dx >= 0) durumlari kapsiyordu. Bu duzeltme o vektorlerin HICBIRINI degistirmez;
 * yalnizca hic test edilmemis ceyrekleri duzeltir.
 */
private fun fold(degrees: Double): Float =
    (if (degrees > 90.0) 180.0 - degrees else degrees).toFloat()

/** Iki nokta arasi oklid mesafesi. */
fun distance(p: Point2D, q: Point2D): Float {
    val dx = q.x - p.x
    val dy = q.y - p.y
    return sqrt(dx * dx + dy * dy)
}
