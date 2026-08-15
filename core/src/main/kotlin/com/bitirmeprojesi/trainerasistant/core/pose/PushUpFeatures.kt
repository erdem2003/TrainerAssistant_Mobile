package com.bitirmeprojesi.trainerasistant.core.pose

import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.LEFT_SHOULDER
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_ANKLE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_HIP
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_KNEE
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType.RIGHT_SHOULDER
import kotlin.math.abs

/**
 * Bir frame'den cikarilan push-up feature'lari.
 *
 * TEK DOGRULUK KAYNAGI: `docs/computer-vision/feature-spec.md` Bolum 2.
 *
 * Her alan bagimsizca `null` olabilir: bir feature'in dayandigi landmark'lardan biri
 * guvensizse yalnizca O feature duser, digerleri uretilmeye devam eder. Hepsini birden
 * `null` yapmak, elimizdeki saglam bilgiyi de atmak olurdu.
 */
data class PushUpFeatures(
    /** Olcek referansi, image-normalized birimde. Setup'ta mesafe kontrolu de bunu kullanir. */
    val torsoLength: Float? = null,

    /** Derece [0, 180]. Push-up'in FAZ SINYALI — ADIM 15 rep'i bununla sayacak. */
    val elbowAngle: Float? = null,

    /**
     * Kalcanin omuz->diz dogrusundan DIKEY sapmasi, torso biriminde. ISARETLI:
     *
     *     > 0  ->  kalca cizginin ALTINDA  ->  SARKMA (sag)     [y asagi artar]
     *     < 0  ->  kalca cizginin USTUNDE  ->  YUKARI KALKMA (pike)
     */
    val hipVerticalOffset: Float? = null,

    /** Govdenin yatayla acisi, derece. 0'a yakin = duzgun plank. */
    val torsoInclination: Float? = null,

    /**
     * Omuzun dikey hizi, torso/saniye. ISARETLI: pozitif = ASAGI (eccentric).
     * Smoothed sinyalden ve gercek `dt` ile hesaplanir.
     */
    val shoulderVelocityY: Float? = null,

    /** Bu frame'de hangi taraf kullanildi. Dataset'e `used_side` olarak yazilacak. */
    val side: SideChoice? = null,
) {
    /** Faz sinyali var mi? Yoksa ADIM 15'teki state machine HOLD'a gecer. */
    val hasPhaseSignal: Boolean get() = elbowAngle != null

    companion object {
        val EMPTY = PushUpFeatures()
    }
}

/**
 * Frame dizisinden push-up feature'lari cikarir.
 *
 * GIRDI SMOOTHED OLMALIDIR: [PoseSmoother]'dan gecmis frame bekler. Hiz feature'i ham
 * sinyalden turev alirsa gurultuyu buyutur (pose-math Bolum 7).
 *
 * Boru hattindaki yeri:
 *
 *     PoseFrame (ham px) -> PoseSmoother -> PushUpFeatureExtractor -> PushUpFeatures
 *
 * DURUM TUTAR: taraf secimi (histerezis) ve hiz icin onceki omuz konumu.
 * THREAD: senkronize DEGILDIR, tek thread'den (analiz thread'i) cagrilmalidir.
 */
class PushUpFeatureExtractor {

    private val sideSelector = SideSelector()

    private var previousShoulderYImg: Float? = null
    private var previousTimestampNanos: Long = 0L

    fun extract(frame: PoseFrame): PushUpFeatures {
        val basis = frame.normalizationBasis() ?: run {
            // Capa yoksa hicbir normalize feature uretilemez (ADR 0004). Hiz gecmisi de
            // gecersiz: geri donuldugunde eski konumdan turev almak sahte bir sicrama uretir.
            previousShoulderYImg = null
            return PushUpFeatures.EMPTY
        }

        // Faz sinyali zinciri (omuz-dirsek-bilek) hangi tarafta daha guvenilir?
        val side = sideSelector.select(
            leftConfidence = frame.elbowConfidence(BodySide.LEFT),
            rightConfidence = frame.elbowConfidence(BodySide.RIGHT),
        )

        return PushUpFeatures(
            torsoLength = basis.torsoLength,
            elbowAngle = side?.let { frame.elbowAngle(it) },
            hipVerticalOffset = side?.let { frame.hipVerticalOffset(basis, it) },
            torsoInclination = frame.torsoInclination(basis),
            shoulderVelocityY = shoulderVelocityY(frame, basis),
            side = side,
        )
    }

    /** Yeni bir sete/egzersize gecerken cagrilir. */
    fun reset() {
        sideSelector.reset()
        previousShoulderYImg = null
        previousTimestampNanos = 0L
    }

    /**
     * Omuzun dikey hizi, torso/saniye.
     *
     * NEDEN IMAGE-NORMALIZED KOORDINATTAN:
     * Normalize koordinatin merkezi mid_hip'tir, yani kalca TANIM GEREGI hep (0,0)'dadir.
     * Hizi orada olcmek anlamsiz olur — kalcanin kendine gore hizi sifirdir. Push-up'ta
     * omuz ve kalca birlikte iner, dolayisiyla kalcaya GORE omuz da neredeyse sabittir.
     * Tempo, vucudun kameraya gore hareketidir; o yuzden turev image-normalized
     * koordinattan alinir ve sonuc torso'ya bolunerek vucut boyundan bagimsiz hale gelir.
     */
    private fun shoulderVelocityY(frame: PoseFrame, basis: NormalizationBasis): Float? {
        // Capa varsa iki omuz da guvenilirdir; yine de tip guvenligi icin kontrol.
        val leftShoulder = frame[LEFT_SHOULDER] ?: return null
        val rightShoulder = frame[RIGHT_SHOULDER] ?: return null

        val currentYImg = (leftShoulder.y + rightShoulder.y) / 2f / frame.imageHeight.toFloat()

        val previousY = previousShoulderYImg
        val elapsedNanos = frame.timestampNanos - previousTimestampNanos

        previousShoulderYImg = currentYImg
        previousTimestampNanos = frame.timestampNanos

        // Ilk frame, zaman ilerlememis veya uzun kesinti: turev alinamaz.
        if (previousY == null || elapsedNanos <= 0L || elapsedNanos > MAX_VELOCITY_GAP_NANOS) {
            return null
        }

        val dtSeconds = elapsedNanos / NANOS_PER_SECOND
        return ((currentYImg - previousY) / basis.torsoLength) / dtSeconds
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000f

        /** Bundan uzun kesintiden sonra turev alinmaz — arada ne olduğunu bilmiyoruz. */
        const val MAX_VELOCITY_GAP_MS = 500L
        const val MAX_VELOCITY_GAP_NANOS = MAX_VELOCITY_GAP_MS * 1_000_000L
    }
}

// ---------------------------------------------------------------------------
//  Feature formulleri — feature-spec.md Bolum 2
// ---------------------------------------------------------------------------

/**
 * `hip_vertical_offset` — kalcanin omuz->diz dogrusundan DIKEY sapmasi, torso biriminde.
 *
 * NEDEN DIKEY SAPMA, DIK (perpendicular) SAPMA DEGIL:
 * Dik sapmanin isareti kullanicinin hangi yone baktigina gore degisir (cross product yon
 * degistirir). Dikey sapma yercekimi yonune dayanir ve yon bagimsizdir. Telefonun dik
 * tutuldugunu Setup Validator zaten garanti edecek.
 *
 * NEDEN `hip_angle` YETMIYOR:
 * Hem sarkma hem yukari kalkma aciyi 180'den uzaklastirir; isaretsiz aci ikisini ayirt
 * edemez. Kullaniciya "kalcani indir" mi "kaldir" mi diyecegimizi bu feature belirler.
 */
fun PoseFrame.hipVerticalOffset(
    basis: NormalizationBasis,
    choice: SideChoice,
): Float? = byChoice(
    choice = choice,
    left = { hipVerticalOffset(basis, BodySide.LEFT) },
    right = { hipVerticalOffset(basis, BodySide.RIGHT) },
)

private fun PoseFrame.hipVerticalOffset(
    basis: NormalizationBasis,
    side: BodySide,
): Float? {
    val shoulder = normalized(if (side == BodySide.LEFT) LEFT_SHOULDER else RIGHT_SHOULDER, basis)
        ?: return null
    val hip = normalized(if (side == BodySide.LEFT) LEFT_HIP else RIGHT_HIP, basis) ?: return null
    val knee = normalized(if (side == BodySide.LEFT) LEFT_KNEE else RIGHT_KNEE, basis) ?: return null

    val span = knee.x - shoulder.x

    // Govde neredeyse dikey: kisi push-up pozisyonunda degil (ayakta ya da cokmus).
    // Bolen sifira giderken sonuc patlar; sacma bir sayi uretmektense olcmuyoruz.
    if (abs(span) < MIN_HORIZONTAL_SPAN) return null

    // Omuz->diz dogrusunun kalcanin x'indeki y degeri.
    val lineY = shoulder.y + (hip.x - shoulder.x) * (knee.y - shoulder.y) / span

    // Koordinat zaten torso biriminde; feature-spec'teki `/ torso_length` burada
    // TEKRARLANMAZ (bkz. dosya sonundaki not).
    return hip.y - lineY
}

/**
 * `torso_inclination` — govdenin yatayla acisi, derece.
 *
 * 0'a yakin = duzgun plank. Setup dogrulamasinda "kisi gercekten push-up pozisyonunda mi"
 * kontrolu icin de kullanilir.
 */
fun PoseFrame.torsoInclination(basis: NormalizationBasis): Float? {
    val midShoulder = midNormalized(LEFT_SHOULDER, RIGHT_SHOULDER, basis) ?: return null
    val midAnkle = midNormalized(LEFT_ANKLE, RIGHT_ANKLE, basis) ?: return null
    return angleToHorizontal(midShoulder, midAnkle)
}

/**
 * Iki landmark'in normalize koordinattaki orta noktasi.
 *
 * IKISI DE guvenilirse ortalama; YALNIZCA BIRI guvenilirse o nokta; ikisi de
 * guvensizse `null`.
 *
 * NEDEN TEK TARAF YETIYOR:
 * Onceki surum iki tarafi birden sart kosuyordu ve bu, yan gorusu imkansiz kiliyordu.
 * Push-up'in birincil gorusu YAN (`required_view = SIDE`) ve yanda uzaktaki uzuv
 * tanim geregi kismen kapalidir — 173 videoluk veri setinde uzak ayak bilegi
 * kayitlarin yarisindan fazlasinda 0.5 esiginin altinda kaldi, `torso_inclination`
 * `null` dondu ve TUM feature vektoru dustu. 95 kayit "takip yetersiz" diye elendi.
 *
 * Ayni kural `isFullBodyVisible`'da zaten yaziliydi ("her eklem icin EN AZ BIR taraf
 * yeterli"); burasi ona uymuyordu.
 *
 * Bu bir TAHMIN DEGILDIR — guvensiz noktaya deger uydurmuyoruz, gorunen noktayi
 * kullaniyoruz. Yan goruste iki ayak bilegi goruntuye neredeyse ayni yere dustugu
 * icin fark ihmal edilebilir; onden goruste ikisi de gorunur, ortalama alinir.
 */
private fun PoseFrame.midNormalized(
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

/** [SideChoice.BOTH] durumunda iki tarafin ortalamasi; biri yoksa digeri. */
private inline fun byChoice(
    choice: SideChoice,
    left: () -> Float?,
    right: () -> Float?,
): Float? = when (choice) {
    SideChoice.LEFT -> left()
    SideChoice.RIGHT -> right()
    SideChoice.BOTH -> {
        val l = left()
        val r = right()
        when {
            l != null && r != null -> (l + r) / 2f
            else -> l ?: r
        }
    }
}

/**
 * Omuz ile dizin yatay acikligi bunun altindaysa `hip_vertical_offset` uretilmez.
 * Birim: torso.
 *
 * DEGER NEREDEN GELDI (2026-08-14 cihaz olcumu):
 * Ilk implementasyonda 0.1 yazilmisti — feature-spec.md'deki sayi birebir alinmisti.
 * Cihazda ayakta duran bir kisi icin omuz-diz yatay farki ~0.16 torso olctuk, yani
 * kapi ACIK kaldi ve dimdik duran birine "kalcan yukarida" (hipOff -0.52 / -0.77)
 * denildi. Olcum: incl 88.9 ve 91.4 derece, yani govde tamamen dikey.
 *
 * feature-spec.md'deki 0.1, koordinatlarin image-normalized oldugu okumaya gore
 * yazilmis: torso ~0.18 iken 0.1 image-height ~0.55 torso eder. Yani spec'in sayisi
 * dogruydu, birim yorumu yanlisti. Esik torso biriminde tutuluyor (mesafeden bagimsiz
 * olsun diye) ama degeri o okumaya denk geliyor.
 *
 * Ayirma payi: gercek push-up'ta bu aciklik ~1.2-1.5 torso, ayakta ~0.16.
 * `tuning_status: initial` — daha fazla kayitla daraltilabilir.
 */
private const val MIN_HORIZONTAL_SPAN = 0.5f
