package com.bitirmeprojesi.trainerasistant.core.workout

import com.bitirmeprojesi.trainerasistant.core.pose.FormFinding
import com.bitirmeprojesi.trainerasistant.core.pose.RepSummary

/**
 * Tekrarlari setlere, setleri oturuma toplar.
 *
 * NEDEN AYRI BIR SINIF:
 * `RepFsm` tek bir tekrarin ic durumunu yonetiyor ve orada kalmali. "Set ne zaman
 * bitti" bambaska bir soru: fizik degil, davranis sorusu. Ikisini ayni sinifta
 * tutmak, tekrar sayma mantigini dinlenme suresi gibi urun kararlariyla kirletirdi.
 *
 * SET BITISI — IKI YOL:
 *
 * 1. **Otomatik**: [SetConfig.restSeconds] boyunca sayilan tekrar gelmezse set biter.
 *    Kullanici zaten dinlenmeye gecmistir; her sette dugmeye basmasini beklemek,
 *    telefonu yerde duran biri icin gercekci degil.
 *
 * 2. **Elle**: [finishSet]. Otomatik algilama her zaman dogru olmaz — kullanici
 *    seti bitirip hemen kalkabilir, ya da uzun bir dinlenmeden sonra ayni seti
 *    surdurmek isteyebilir. Kontrolu tamamen otomatige birakmak, yanlis bolunmus
 *    bir seti duzeltmenin yolunu kapatirdi.
 *
 * BOS SET YAZILMAZ: tekrar icermeyen bir "set" veri degil gurultudur.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */
class SetTracker(
    private val config: SetConfig = SetConfig(),
    /**
     * Duvar saati kaynagi.
     *
     * Enjekte ediliyor cunku testlerde `System.currentTimeMillis()` kullanmak
     * testi saate baglar. Ayrica sensor saati (nanos) ile duvar saatinin
     * (millis) ayri tutulmasi gerekiyor: ilki sure olcer, ikincisi kayit tarihi.
     */
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private val reps = mutableListOf<CompletedRep>()
    private val completedSets = mutableListOf<CompletedSet>()

    private var setStartedAtMillis = 0L

    /**
     * Son tekrar DENEMESININ zamani — sayilan da sayilmayan da.
     *
     * ★ NEDEN "SAYILAN TEKRAR" DEGIL ★
     * Bu alanin cevapladigi soru "kullanici en son ne zaman calisti", "en son ne
     * zaman basarili oldu" degil. Yalnizca sayilan tekrarla tazelenseydi,
     * tekrarlari ROM/tempo kapisindan gecmeyen ama gercekten ugrasan biri
     * (ozellikle squat'ta, `minRom` sikiyken) [SetConfig.restSeconds] sonra
     * setini HAREKET ORTASINDA kapanmis bulurdu.
     *
     * Kayda yine yalnizca sayilan tekrarlar giriyor ([reps]); degisen tek sey
     * "ne zaman durdu" olcumu.
     */
    private var lastActivityNanos = 0L

    /**
     * Son SAYILAN tekrarin zamani — dinlenme sayaci bunu kullanir.
     *
     * [lastActivityNanos]'tan AYRI: "set bitti mi" ile "ne kadardir dinleniyorum"
     * ayri sorular. Dinlenme suresi, kullanicinin gercekten tamamladigi son
     * tekrardan olculur; basarisiz denemeler dinlenmeyi geciktirmez.
     */
    private var lastCountedRepNanos = 0L

    /** Su anki setteki tekrar sayisi. */
    val currentRepCount: Int get() = reps.size

    /** Kacinci settesin (1'den baslar). Aktif set yoksa bir sonrakinin numarasi. */
    val currentSetIndex: Int get() = completedSets.size + 1

    /** Kapanmis setler. */
    val sets: List<CompletedSet> get() = completedSets.toList()

    val totalReps: Int get() = completedSets.sumOf { it.repCount } + reps.size

    /**
     * Bir tekrar sonuclandi — sayilan da sayilmayan da.
     *
     * Sayilmayan tekrarlar (`TOO_FAST`, `INSUFFICIENT_ROM`...) KAYDEDILMEZ: kayit
     * "ne yaptim" sorusunun cevabi ve sayilmayan bir tekrar yapilmis sayilmiyor.
     * Ama AKTIVITE olarak sayilirlar ([lastActivityNanos]) — kullanici calisiyor,
     * yalnizca kapidan gecemiyor.
     */
    fun onRep(summary: RepSummary, findings: List<FormFinding>, timestampNanos: Long) {
        // Once aktivite: basarisiz deneme de "calisiyor" demektir ve seti
        // otomatik kapatan sayaci tazelemelidir.
        lastActivityNanos = timestampNanos

        if (!summary.isCounted) return

        if (reps.isEmpty()) setStartedAtMillis = clock()
        lastCountedRepNanos = timestampNanos

        reps += CompletedRep(
            index = reps.size + 1,
            durationSeconds = summary.durationSeconds,
            eccentricSeconds = summary.eccentricSeconds,
            concentricSeconds = summary.concentricSeconds,
            rom = summary.rom,
            formErrors = findings.map { it.error },
        )
    }

    /**
     * Her karede cagrilir; dinlenme suresi dolduysa seti kapatir.
     *
     * @return Kapanan set, ya da `null`.
     */
    fun tick(timestampNanos: Long): CompletedSet? {
        if (reps.isEmpty()) return null

        // AKTIVITEDEN olculuyor, son sayilan tekrardan degil: bkz. [lastActivityNanos].
        val idleSeconds = (timestampNanos - lastActivityNanos) / NANOS_PER_SECOND
        if (idleSeconds < config.restSeconds) return null

        return closeSet()
    }

    /** Kullanici seti elle bitirdi. Bos setse `null` doner ve hicbir sey yazilmaz. */
    fun finishSet(): CompletedSet? {
        if (reps.isEmpty()) return null
        return closeSet()
    }

    /**
     * Setler arasi dinlenme durumu. Aktif set varsa ya da hic set kapanmadiysa `null`.
     *
     * ★ SAYIM SET KAPANISINDAN DEGIL, SON TEKRARDAN BASLIYOR ★
     * Otomatik kapanma son tekrardan [SetConfig.restSeconds] saniye SONRA olur.
     * Sayaci kapanis aninda baslatsaydik kullaniciya 20 saniyelik bir yalan
     * soylemis olurduk: o zaten dinlenmeye baslamisti. Elle bitirmede de ayni
     * kaynak kullaniliyor, boylece iki yol ayni sonucu veriyor.
     *
     * Hedef gectikten sonra sayac DURMUYOR, [RestState.elapsedSeconds] artmaya
     * devam ediyor — "3 dakikadir dinleniyorsun" bilgisi, sifirda donmus bir
     * sayactan daha faydali.
     */
    fun restState(timestampNanos: Long): RestState? {
        if (reps.isNotEmpty() || completedSets.isEmpty()) return null

        val elapsed = (timestampNanos - lastCountedRepNanos) / NANOS_PER_SECOND
        return RestState(
            elapsedSeconds = elapsed,
            targetSeconds = config.restTargetSeconds,
        )
    }

    /**
     * Oturumu kayda cevirir. Acik set varsa once kapatilir — yarim kalan bir set
     * kaybolmamali.
     */
    fun toRecord(id: String, exerciseId: String = WorkoutRecord.PUSH_UP): WorkoutRecord? {
        finishSet()
        if (completedSets.isEmpty()) return null

        return WorkoutRecord(
            id = id,
            exerciseId = exerciseId,
            startedAtMillis = completedSets.first().startedAtMillis,
            endedAtMillis = completedSets.last().endedAtMillis,
            sets = completedSets.toList(),
        )
    }

    fun reset() {
        reps.clear()
        completedSets.clear()
        setStartedAtMillis = 0L
        lastActivityNanos = 0L
        lastCountedRepNanos = 0L
    }

    private fun closeSet(): CompletedSet {
        val set = CompletedSet(
            index = completedSets.size + 1,
            startedAtMillis = setStartedAtMillis,
            endedAtMillis = clock(),
            reps = reps.toList(),
        )
        completedSets += set
        reps.clear()
        return set
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000f
    }
}

data class SetConfig(
    /**
     * Bu kadar saniye tekrar gelmezse set bitmis sayilir.
     *
     * 20 saniye: tipik bir sinav seti icinde tekrarlar arasi bosluk 1-3 saniye,
     * setler arasi dinlenme ise 30-90 saniye. 20 ikisinin arasinda genis bir pay
     * birakiyor — yorulan birinin son tekrarlari yavaslar ve o seti bolmemeliyiz.
     */
    val restSeconds: Float = 20f,

    /**
     * Onerilen dinlenme suresi — geri sayim bunun uzerinden gosterilir.
     *
     * [restSeconds] ILE KARISTIRILMAMALI: o "set bitti mi" sorusunun cevabi ve bir
     * OLCUM esigidir. Bu ise bir ONERI — gectiginde hicbir sey kapanmaz, yalnizca
     * "hazir misin" denir. Ikisini tek degere baglamak, seti erken bolmemek icin
     * secilen 20 saniyeyi ayni zamanda dinlenme tavsiyesi yapardi.
     *
     * 60 saniye: hipertrofi calismasinda tipik aralik 30-90 saniye; ortasi
     * secildi. Kullanicidan alinmiyor cunku bu bir tercih ekrani daha demek ve
     * degeri henuz olculmedi — sabit tutup gozlemek dogru sira.
     */
    val restTargetSeconds: Float = 60f,
)

/**
 * Setler arasi dinlenmenin o anki hali.
 *
 * Ham veriyi (gecen sure) tasiyor, karari degil: "geri sayim gosterilsin mi",
 * "hangi renkte" gibi sorular UI'nin. Bu ayrim sayesinde ayni durum emulatorsuz
 * test edilebiliyor.
 */
data class RestState(
    /** Son SAYILAN tekrardan bu yana gecen sure. Hedef gecilse de artmaya devam eder. */
    val elapsedSeconds: Float,
    /** Onerilen dinlenme — [SetConfig.restTargetSeconds]. */
    val targetSeconds: Float,
) {
    /** Hedefe kalan sure; hedef gecildiyse `0`. */
    val remainingSeconds: Float get() = (targetSeconds - elapsedSeconds).coerceAtLeast(0f)

    /** Onerilen sure doldu mu. */
    val isComplete: Boolean get() = elapsedSeconds >= targetSeconds

    /** Ilerleme [0,1] — halka/cubuk cizimi icin. */
    val progress: Float
        get() = if (targetSeconds <= 0f) 1f else (elapsedSeconds / targetSeconds).coerceIn(0f, 1f)
}
