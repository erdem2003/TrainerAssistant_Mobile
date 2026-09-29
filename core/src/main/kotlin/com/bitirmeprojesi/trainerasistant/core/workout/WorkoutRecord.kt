package com.bitirmeprojesi.trainerasistant.core.workout

import com.bitirmeprojesi.trainerasistant.core.pose.FormError

/**
 * Antrenman kaydinin VERI SOZLESMESI.
 *
 * NEDEN `:core`'DA VE NEDEN ANNOTATION YOK:
 * Bu modeller hem yerel veritabanina (Room, `:app`) hem ileride `workout` servisine
 * (Phase 10) gidecek. Ikisi de bu sekle uyacak. `:core` saf JVM oldugu icin
 * (ADR 0008) burada Room annotation'i olamaz — ve olmamasi iyi: sozlesme bir
 * saklama teknolojisine bagli olmamali. Room varliklari `:app` tarafinda bunlari
 * AYNALIYOR, tersi degil.
 *
 * NEDEN TEKRAR BASINA KAYIT, SADECE TOPLAM DEGIL:
 * Toplam sayi ham veriden her zaman hesaplanabilir; ham veri toplamdan
 * hesaplanamaz. "Form hatalarim son iki haftada azaldi mi" sorusu ancak tekrar
 * duzeyinde cevaplanir. 20 tekrarlik bir set 20 satir — maliyeti yok.
 *
 * NE SAKLANMIYOR: landmark ve poz verisi. ADR 0002 geregi goruntu turevi veri
 * cihazda kalir; ayrica boyutu bin kat buyuk ve bu analiz icin gereksiz.
 *
 * ZAMAN — IKI FARKLI SAAT, BILINCLI:
 * Olcum icinde SENSOR saati kullanilir (`timestampNanos`); sistem saati uykudan
 * ve saat degisiminden etkilenir, sure olcumunu bozar. Ama KAYIT icin duvar saati
 * gerekir — kullanici "dun 14:30" gormek ister. Bu yuzden sureler `Float` saniye
 * (sensor turevi), zaman damgalari epoch milisaniye.
 */

/** Tek bir sayilan tekrar. */
data class CompletedRep(
    /** Set icindeki sirasi, 1'den baslar. */
    val index: Int,
    val durationSeconds: Float,
    /** Inis fazi. Kontrollu inis form kalitesinin en iyi tek gostergesi. */
    val eccentricSeconds: Float,
    /** Cikis fazi. */
    val concentricSeconds: Float,
    /** Faz sinyalinin kat ettigi aralik [0,1]. */
    val rom: Float,
    /** Bu tekrarda tespit edilen form hatalari, onceliğe gore sirali. */
    val formErrors: List<FormError> = emptyList(),
)

/** Tamamlanmis bir set. */
data class CompletedSet(
    /** Oturum icindeki sirasi, 1'den baslar. */
    val index: Int,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val reps: List<CompletedRep>,
) {
    val repCount: Int get() = reps.size

    val durationSeconds: Float get() = (endedAtMillis - startedAtMillis) / 1000f

    /** Kac tekrarda en az bir form hatasi vardi. */
    val repsWithErrors: Int get() = reps.count { it.formErrors.isNotEmpty() }

    /** Hata turu -> kac tekrarda gorulduğu. Set ozeti ekrani bunu gosteriyor. */
    fun errorCounts(): Map<FormError, Int> {
        val counts = mutableMapOf<FormError, Int>()
        reps.forEach { rep ->
            rep.formErrors.forEach { error ->
                counts[error] = (counts[error] ?: 0) + 1
            }
        }
        return counts
    }
}

/**
 * Setlerden olusan bir antrenman oturumu.
 *
 * `id` ISTEMCIDE uretiliyor (UUID), sunucuda degil.
 *
 * NEDEN: kayitlar backend'e senkronize olurken hayatta kalmali. Sunucu ID uretirse
 * istemci-sunucu ID eslemesi tutmak gerekir; istemci UUID uretirse ayni oturumu iki
 * kez gondermek TEK kayit uretir. ADR 0006'daki idempotent consumer kararinin
 * istemci tarafi budur — senkron mantigi backend gelmeden once dogru sekilde
 * hazirlanmis oluyor.
 */
data class WorkoutRecord(
    val id: String,
    val exerciseId: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val sets: List<CompletedSet>,
) {
    val totalReps: Int get() = sets.sumOf { it.repCount }
    val totalSets: Int get() = sets.size

    companion object {
        /** `workout-service` `exercises` tablosundaki kimlikler. */
        const val PUSH_UP = "push_up"
        const val SIT_UP = "sit_up"
        const val SQUAT = "squat"
        const val BENCH_PRESS = "bench_press"
        const val DEADLIFT = "deadlift"
        const val LUNGE = "lunge"
        const val GLUTE_BRIDGE = "glute_bridge"
    }
}

/**
 * Kaydin senkron durumu.
 *
 * Backend HENUZ YOK ama alan simdiden yaziliyor: sonradan eklemek sema gocu
 * gerektirirdi ve gocun tasiyacagi dogru varsayilan belirsiz olurdu (mevcut
 * kayitlar gonderildi mi, gonderilmedi mi?).
 */
enum class SyncState { PENDING, SYNCED }
