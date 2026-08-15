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
    private var lastRepNanos = 0L

    /** Su anki setteki tekrar sayisi. */
    val currentRepCount: Int get() = reps.size

    /** Kacinci settesin (1'den baslar). Aktif set yoksa bir sonrakinin numarasi. */
    val currentSetIndex: Int get() = completedSets.size + 1

    /** Kapanmis setler. */
    val sets: List<CompletedSet> get() = completedSets.toList()

    val totalReps: Int get() = completedSets.sumOf { it.repCount } + reps.size

    /**
     * Sayilan bir tekrar geldi.
     *
     * Sayilmayan tekrarlar (`TOO_FAST`, `INSUFFICIENT_ROM`...) KAYDEDILMEZ. Kayit
     * "ne yaptim" sorusunun cevabi; sayilmayan bir tekrar yapilmis sayilmiyor.
     */
    fun onRep(summary: RepSummary, findings: List<FormFinding>, timestampNanos: Long) {
        if (!summary.isCounted) return

        if (reps.isEmpty()) setStartedAtMillis = clock()
        lastRepNanos = timestampNanos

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

        val idleSeconds = (timestampNanos - lastRepNanos) / NANOS_PER_SECOND
        if (idleSeconds < config.restSeconds) return null

        return closeSet()
    }

    /** Kullanici seti elle bitirdi. Bos setse `null` doner ve hicbir sey yazilmaz. */
    fun finishSet(): CompletedSet? {
        if (reps.isEmpty()) return null
        return closeSet()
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
        lastRepNanos = 0L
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
)
