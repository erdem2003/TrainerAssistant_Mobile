package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import kotlin.math.sqrt

/**
 * Normalizasyon — ham piksel koordinatini vucut-goreli koordinata cevirir.
 *
 * TEK DOGRULUK KAYNAGI: `.claude/skills/pose-math/SKILL.md` Bolum 3 (ADR 0004).
 * Vektorler: `references/test-vectors.md` N1-N6 + olcek degismezligi.
 *
 * NEDEN GEREKLI:
 * Acilar zaten olcek ve oteleme degismezdir; sorun MESAFE feature'larindadir.
 * "Kalca 40 piksel sarkti" hicbir sey ifade etmez: kameraya yakin duran uzun boylu
 * birinde bu ihmal edilebilir, uzakta duran kisa boylu birinde ciddi bir hatadir.
 * Ayni sayi iki zit karara goturur, yani piksel cinsinden esik YAZILAMAZ.
 *
 * Normalizasyondan sonra birim "torso"dur: 1.0 = bir govde boyu. "sarkma > 0.15 torso"
 * esigi her kullanicida, her mesafede ve her cozunurlukte ayni anlama gelir.
 *
 * UC ASAMA, SIRASI BAGLAYICI:
 *   1. Cihaz bagimsizligi : x/image_height, y/image_height
 *   2. Smoothing          : One-Euro (ADIM 11 — HENUZ YOK, buraya girecek)
 *   3. Vucut-goreli       : origin = mid_hip, olcek = distance(mid_shoulder, mid_hip)
 *
 * Adim 1'de genislikle DEGIL yukseklikle bolunur; boylece en-boy orani korunur ve
 * farkli cozunurlukler ayni sayilari uretir.
 */

/**
 * Normalize koordinat. Birim: **torso** (1.0 = bir govde boyu).
 *
 * Ham [Landmark]'tan ayri bir tip olmasinin sebebi: ikisini karistirmak sessiz bir
 * hatadir. Piksel bekleyen bir yere normalize deger vermek derlenir ama sonuc sacmalar.
 * Tip ayrimi bunu derleme zamaninda yakalar.
 */
data class NormPoint(
    override val x: Float,
    override val y: Float,
) : Point2D

/**
 * Bir frame'in normalizasyon capasi: origin ve olcek.
 *
 * Frame basina BIR KEZ hesaplanir ([PoseFrame.normalizationBasis]), sonra istenen
 * landmark'lar tek tek cevrilir. Butun landmark'lari pesinen cevirip Map uretmiyoruz:
 * frame basina bir feature yalnizca birkac noktaya bakar, 17 noktanin hepsini cevirmek
 * ve her frame'de yeni bir Map ayirmak gercek zamanli dongude bosa maliyet olurdu.
 *
 * THREAD: Degismezdir (immutable), paylasilmasi guvenlidir.
 */
class NormalizationBasis internal constructor(
    /** Adim 1'in bolen degeri. */
    private val imageHeight: Float,
    /**
     * Origin = mid_hip, **image-normalized** koordinatta ([0,1] civari).
     *
     * Disariya acik, cunku `camera_drift` gibi feature'lar vucut-goreli DEGIL
     * kamera-goreli hareketi olcer: normalize koordinatta mid_hip tanim geregi hep
     * (0,0)'dadir, orada olcum yapmak anlamsiz olur.
     */
    val midHipXImage: Float,
    val midHipYImage: Float,
    /** Olcek = distance(mid_shoulder, mid_hip), image-normalized koordinatta. */
    val torsoLength: Float,
) {
    /**
     * Ham piksel noktasini normalize koordinata cevirir.
     *
     * Guven kontrolu YAPMAZ — cagiran taraf noktanin guvenilir oldugunu bilmelidir.
     * Guven kapisiyla birlikte isteyen [PoseFrame.normalized] kullanir.
     */
    fun normalize(point: Point2D): NormPoint {
        // Adim 1: piksel -> oran
        val xImg = point.x / imageHeight
        val yImg = point.y / imageHeight
        // Adim 3: hip-centered + torso-scaled
        return NormPoint(
            x = (xImg - midHipXImage) / torsoLength,
            y = (yImg - midHipYImage) / torsoLength,
        )
    }

    companion object {
        /**
         * Gecerlilik kapisi. Bunun ALTINDA capa guvenilmez sayilir ve tum normalize
         * feature'lar `null` doner.
         *
         * Torso goruntu yuksekliginin %5'inden kisaysa kisi ya cok uzakta ya da omuz/kalca
         * landmark'lari bozuk. Kucuk bir olcege bolmek gurultuyu buyutur: 1 piksellik
         * titreme normalize koordinatta devasa bir sicramaya donusur.
         */
        const val MIN_TORSO_LENGTH = 0.05f
    }
}

/**
 * Bu frame'in normalizasyon capasi, ya da hesaplanamiyorsa `null`.
 *
 * `null` DONME SEBEPLERI:
 *  - Goruntu yuksekligi bilinmiyor (bos frame)
 *  - Dort capa landmark'indan (iki omuz + iki kalca) biri bile guvensiz
 *  - torso_length < [NormalizationBasis.MIN_TORSO_LENGTH]
 *
 * ADR 0004'un bilincli sonucu: capa bozuksa HICBIR normalize feature uretilemez.
 * Tek bir kayip landmark tum frame'i gecersiz kilabilir — kabul edilmistir, cunku
 * bozuk bir capa hatayi tek noktadan tum feature'lara yayardi.
 */
fun PoseFrame.normalizationBasis(): NormalizationBasis? {
    if (imageHeight <= 0) return null
    if (!areReliable(LEFT_SHOULDER, RIGHT_SHOULDER, LEFT_HIP, RIGHT_HIP)) return null

    val leftShoulder = this[LEFT_SHOULDER] ?: return null
    val rightShoulder = this[RIGHT_SHOULDER] ?: return null
    val leftHip = this[LEFT_HIP] ?: return null
    val rightHip = this[RIGHT_HIP] ?: return null

    val height = imageHeight.toFloat()

    // Adim 1 ile Adim 3'un orta noktasi: capa da image-normalized koordinatta.
    val midShoulderX = (leftShoulder.x + rightShoulder.x) / 2f / height
    val midShoulderY = (leftShoulder.y + rightShoulder.y) / 2f / height
    val midHipX = (leftHip.x + rightHip.x) / 2f / height
    val midHipY = (leftHip.y + rightHip.y) / 2f / height

    // Double'da hesaplaniyor: Python tarafi (parity) bastan sona double kullaniyor ve
    // Float sqrt'in yuvarlamasi sinir degerde (tam 0.05) kapinin yanlis tarafina dusebilir.
    val dx = (midShoulderX - midHipX).toDouble()
    val dy = (midShoulderY - midHipY).toDouble()
    val torsoLength = sqrt(dx * dx + dy * dy).toFloat()

    if (torsoLength < NormalizationBasis.MIN_TORSO_LENGTH) return null

    return NormalizationBasis(
        imageHeight = height,
        midHipXImage = midHipX,
        midHipYImage = midHipY,
        torsoLength = torsoLength,
    )
}

/**
 * Verilen landmark'in normalize koordinati — hem capa hem landmark guvenilirse.
 *
 * @return Landmark yoksa, guveni esigin altindaysa veya capa hesaplanamiyorsa `null`.
 */
fun PoseFrame.normalized(type: LandmarkType, basis: NormalizationBasis): NormPoint? {
    if (!isReliable(type)) return null
    val landmark = this[type] ?: return null
    return basis.normalize(landmark)
}

/**
 * Iki landmark'in normalize koordinattaki orta noktasi.
 *
 * IKISI DE guvenilirse ortalama; YALNIZCA BIRI guvenilirse o nokta; ikisi de
 * guvensizse `null`.
 *
 * NEDEN TEK TARAF YETIYOR:
 * Onceki surum iki tarafi birden sart kosuyordu ve bu, yan gorusu imkansiz kiliyordu.
 * Yan goruste uzaktaki uzuv tanim geregi kismen kapalidir — 173 videoluk push-up
 * veri setinde uzak ayak bilegi kayitlarin yarisindan fazlasinda 0.5 esiginin altinda
 * kaldi, `torso_inclination` `null` dondu ve TUM feature vektoru dustu. 95 kayit
 * "takip yetersiz" diye elendi (bkz. trainer_ann/OZET.md §3).
 *
 * Ayni kural `isFullBodyVisible`'da zaten yaziliydi ("her eklem icin EN AZ BIR taraf
 * yeterli"); burasi ona uymuyordu.
 *
 * Bu bir TAHMIN DEGILDIR — guvensiz noktaya deger uydurmuyoruz, gorunen noktayi
 * kullaniyoruz. Yan goruste iki taraf goruntuye neredeyse ayni yere dustugu icin fark
 * ihmal edilebilir; onden goruste ikisi de gorunur, ortalama alinir.
 *
 * NEDEN BURADA, `PushUpFeatures` ICINDE DEGIL: mekik eklenirken ikinci bir feature
 * cikarici da ayni orta noktalara ihtiyac duydu. Kopyalanmasi, iki egzersizin ayni
 * geometriyi zamanla farkli hesaplamasi demek olurdu.
 */
fun PoseFrame.midNormalized(
    a: LandmarkType,
    b: LandmarkType,
    basis: NormalizationBasis,
): NormPoint? {
    val pa = normalized(a, basis)
    val pb = normalized(b, basis)
    return when {
        pa != null && pb != null -> NormPoint((pa.x + pb.x) / 2f, (pa.y + pb.y) / 2f)
        else -> pa ?: pb
    }
}
