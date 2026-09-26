package com.bitirmeprojesi.trainerasistantmobile.ml

import android.content.Context
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.ml.ClassifierOutput
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClass
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClassifier
import com.bitirmeprojesi.trainerasistant.core.ml.PoseFeatures
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

private const val TAG = "TflitePhaseClassifier"

/**
 * Faz sinif landiricinin TFLite ile kosan hali.
 *
 * NEDEN `:app`'TE, `:core`'DA DEGIL:
 * `:core` saf JVM ve ucuncu parti bagimlilik almiyor (ADR 0008). TFLite bir Android
 * kutuphanesi. Bolum: `:core` sozlesmeyi tanimlar ([PhaseClassifier]), `:app` onu
 * kosturur. Boylece `:core` testleri emulatorsuz kosmaya devam ediyor.
 *
 * EGZERSIZ BASINA BIR MODEL:
 * Her egzersizin kendi `.tflite` + `meta.json` cifti var ([ExerciseModel]). Tek
 * birlesik cok-sinifli model yerine bu secildi cunku yeni egzersiz eklemek mevcut
 * modelleri hic degistirmiyor — calisan push-up'ta regresyon riski sifir. Model
 * ~5.5 KB; on egzersiz 55 KB eder, onemsiz.
 *
 * OLCEKLEME BURADA, CAGIRAN TARAFTA DEGIL:
 * Model standardize edilmis girdiyle egitildi. `mean`/`std` degerleri modelin
 * ayrilmaz parcasi ve modelin yaninda, ayni klasorde tasinan bir dosyadan okunuyor.
 * Cagiran tarafa birakmak iki yerde tutulan bir cift demek olurdu; biri guncellenip
 * digeri unutuldugunda model calismaya devam eder ama YANLIS tahmin uretir — sessiz
 * hatalarin en pahalisi.
 *
 * FEATURE'LAR ISIMLE ESLESIYOR, SIRAYLA DEGIL:
 * Metadata'daki sutun adlari [PoseFeatures.NAMES] katalogunda aranip indeks haritasi
 * kuruluyor. Boylece kataloga yeni feature eklemek eski modelleri bozmuyor ve her
 * egzersiz kendi alt kumesini secebiliyor. Bilinmeyen bir isimde yukleme HATA verir —
 * sessizce atlamak, modelin bekledigi sutunu almadan calismasi demek olurdu.
 *
 * THREAD: [Interpreter] senkronize degildir. Tek thread'den (analiz thread'i)
 * cagrilmalidir — boru hattinin geri kalaniyla ayni kisit.
 */
class TflitePhaseClassifier private constructor(
    private val interpreter: Interpreter,
    override val featureIndices: IntArray,
    private val mean: FloatArray,
    private val std: FloatArray,
) : PhaseClassifier, Closeable {

    private val input = ByteBuffer.allocateDirect(featureIndices.size * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())

    private val output = Array(1) { FloatArray(PhaseClass.entries.size) }

    override fun classify(features: FloatArray): ClassifierOutput? {
        if (features.size != featureIndices.size) return null

        input.rewind()
        for (i in features.indices) {
            val value = (features[i] - mean[i]) / std[i]
            // Bozuk bir girdiyi modele vermek yerine kareyi atliyoruz: NaN girdi
            // NaN olasilik uretir ve argmax sessizce ilk sinifi secer.
            if (value.isNaN() || value.isInfinite()) return null
            input.putFloat(value)
        }
        input.rewind()

        return runCatching {
            interpreter.run(input, output)
            ClassifierOutput(output[0].copyOf())
        }.onFailure { Log.e(TAG, "cikarim hatasi", it) }.getOrNull()
    }

    override fun close() = interpreter.close()

    companion object {

        /**
         * Asset'lerden yukler.
         *
         * @return Model yoksa ya da bozuksa `null` — cagiran taraf kural tabanli
         *   yola dusebilir. Uygulamayi acilista cokertmek, bir gelistirme araci
         *   eksik diye kullaniciyi urunden etmek olurdu.
         */
        fun load(context: Context, model: ExerciseModel): TflitePhaseClassifier? = runCatching {
            val meta = JSONObject(
                context.assets.open(model.metaAsset).bufferedReader().use { it.readText() }
            )

            val indices = readFeatureIndices(meta)
            verifyLabelOrder(meta)

            val scaler = meta.getJSONObject("scaler")
            val mean = scaler.getJSONArray("mean").toFloatArray()
            val std = scaler.getJSONArray("std").toFloatArray()
            require(mean.size == indices.size && std.size == indices.size) {
                "olcekleme boyutu ${mean.size}/${std.size}, beklenen ${indices.size}"
            }

            // Bellek esleme: model dosyasi kopyalanmadan dogrudan okunuyor.
            // `noCompress` ayari bunun icin gerekli (bkz. app/build.gradle.kts).
            val fd = context.assets.openFd(model.modelAsset)
            val buffer = fd.createInputStream().use { stream ->
                stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }

            val options = Interpreter.Options().apply {
                // Birkac yuz parametre icin tek thread fazlasiyla yeterli; ikinci bir
                // thread acmak analiz thread'iyle CPU yarisir ve FPS'i dusurur.
                numThreads = 1
            }

            TflitePhaseClassifier(Interpreter(buffer, options), indices, mean, std)
        }.onFailure { Log.e(TAG, "model yuklenemedi (${model.modelAsset}) — kural tabanli yola dusuluyor", it) }
            .getOrNull()

        /** Metadata'daki feature adlarini katalog indekslerine cevirir. */
        private fun readFeatureIndices(meta: JSONObject): IntArray {
            val names = meta.getJSONArray("features")
            val list = List(names.length()) { names.getString(it) }
            // Bilinmeyen isimde `IllegalArgumentException` firlatir; runCatching
            // yakalar ve yukleme `null` doner.
            return PoseFeatures.indicesOf(list)
        }

        private fun verifyLabelOrder(meta: JSONObject) {
            val labels = meta.getJSONArray("labels")
            require(labels.length() == PhaseClass.entries.size) {
                "sinif sayisi ${labels.length()}, beklenen ${PhaseClass.entries.size}"
            }
            PhaseClass.entries.forEachIndexed { i, expected ->
                require(labels.getString(i) == expected.name) {
                    "sinif sirasi uyusmuyor: model[$i]='${labels.getString(i)}', " +
                        "kod[$i]='${expected.name}'"
                }
            }
        }

        private fun org.json.JSONArray.toFloatArray() =
            FloatArray(length()) { getDouble(it).toFloat() }
    }
}

/**
 * Bir egzersizin egitilmis modelinin asset adlari.
 *
 * Yeni egzersiz eklemek: iki dosyayi `assets/` altina koyup buraya bir satir eklemek.
 * Model henuz egitilmemisse buraya satir EKLENMEZ — eksik asset zaten `null` yukleme
 * ve kural tabanli yola dusme demek, ama olmayan bir dosyayi kodda ilan etmek
 * "var ama bozuk" izlenimi verir.
 */
enum class ExerciseModel(
    /** `:core` [com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord] kimligi. */
    val exerciseId: String,
    val modelAsset: String,
    val metaAsset: String,
) {
    PUSH_UP(WorkoutRecord.PUSH_UP, "pushup_classifier.tflite", "pushup_classifier_meta.json"),

    /**
     * Sit-up.
     *
     * ★ OLCULDU VE KANITLANDI ★ `evaluate.py situp`: baseline %92.7, ag %96.6,
     * fark +%3.8, `n_test_sources=7` (esik: ≥5). Kalibrasyon bu yuzden
     * atlaniyor — model kisiden bagimsiz zaten ogrendi.
     */
    SIT_UP(WorkoutRecord.SIT_UP, "situp_classifier.tflite", "situp_classifier_meta.json"),

    ;
    // ★ SQUAT BURADA YOK — BILINCLI ★
    // Model EGITILDI (`trainer_ann/model_squat/`, asset'ler hala
    // `assets/squat_classifier*` altinda duruyor) ama DEGERI OLCULUP
    // KANITLANAMADI: `evaluate.py squat` agi %100, iki satirlik sabit esigi de
    // %100 buldu — fark +0.0000, karsilastirma ayirt edici degil cunku test
    // kumesi yalnizca 3 kayit (11 squat videosundan bolundu; esik ≥5).
    //
    // Once "kural yoluyla ayni sonucu veriyor, zarari yok" gerekcesiyle yine de
    // baglanmisti — ama bunun BEDELI vardi: baglaninca `WorkoutSession`
    // kalibrasyonu ATLAR (bkz. `WorkoutSession.kt` — model varsa kalibrasyon
    // hic olmaz) ve squat kullanicisi HICBIR ZAMAN kisisel kalibrasyon
    // deneyimi gormuyordu. Sinav/mekikte bu atlama olcumle KAZANILMISTI;
    // squat'ta sadece VARSAYILMISTI. Roadmap Phase 8 cikis kriteri acikti:
    // "ag esigi yenmiyorsa satir silinmeli" — silindi. Yeniden egitilip
    // gercekten kanitlanirsa (`evaluate.py squat`, `n_test_sources ≥ 5` ve
    // pozitif delta) buraya geri eklenebilir; asset dosyalari o gun icin
    // duruyor.
    //
    // ★ BENCH_PRESS BURADA YOK — BILINCLI ★
    // Model EGITILDI (`trainer_ann/model_bench_press/`, asset'ler
    // `assets/benchpress_classifier*` altinda duruyor) ama `evaluate.py
    // bench_press` iki ayri kanittan REDDETTI:
    //  1. `n_test_sources=5` (esik: ≥5, TAM sinirda) — delta +%6.5, harfi
    //     harfine "kanitlandi" sayilirdi.
    //  2. AMA tekrar sayimi (etiketten BAGIMSIZ olcum) yalnizca %20 dogru
    //     (5 klipten 1'i) — iki NEGATIF klipte bile 2 tekrar "saydi". Permutation
    //     importance de agin faz sinyalini (`elbow_angle`) NEREDEYSE HIC
    //     kullanmadigini gosteriyor (+0.14 knee_angle'a karsi -0.01 elbow_angle) —
    //     ag gercek hareketi degil, kucuk/gurultulu veri setindeki tesaduefi bir
    //     iliskiyi ogrenmis. Sinif dogrulugu deltasi TEK BASINA yaniltici oldugunda
    //     `evaluate.py`'nin ikinci olcumunun (tekrar sayimi) tam bunun icin
    //     var oldugu — squat'in dustugu tuzagin BASKA bir varyanti.
    //
    // ★ DEADLIFT BURADA YOK — BILINCLI ★
    // Model EGITILDI (`trainer_ann/model_deadlift/`, asset'ler
    // `assets/deadlift_classifier*` altinda duruyor). Sinif dogrulugu GUCLU
    // (`n_test_sources=12`, delta +%37.5, permutation importance faz sinyalini
    // — `hip_angle` — gercekten kullaniyor) ama tekrar sayimi yine de yalnizca
    // %50 dogru (12 klipten 6'si). Sinif bazinda dogru olmak kare kare dogru
    // olmak demek degil — ardisik karelerdeki kucuk kayma bile crude sayacin
    // (evaluate.py'nin RepFsm TAKLIDI, histerezissiz) sayimini bozuyor. Cihazdaki
    // gercek `RepFsm` histerezis/sure kapilariyla daha iyi davranabilir ama bu
    // OLCULMEDI — varsayimla baglanmiyor.
    //
    // IKISI DE kural tabanli yolda (kalibrasyon + `hip_angle`/`elbow_angle` faz
    // sinyali) calisiyor — dogru, calisan bir yol; sadece kisiden bagimsiz
    // ogrenilmis DEGIL. Daha buyuk/temiz bir veri setiyle (ozellikle bench
    // press'in takip basarisiz olan %71'i — 119 kayittan yalnizca 35'i
    // kabul edildi, cogu "takip yetersiz") yeniden egitilip gercekten
    // kanitlanirsa buraya eklenebilir.

    companion object {
        /**
         * Kimlikten model. Modeli olmayan bir egzersizde `null` — cagiran taraf
         * kural tabanli yola duser, bu gecerli bir durum.
         */
        fun of(exerciseId: String): ExerciseModel? =
            entries.firstOrNull { it.exerciseId == exerciseId }
    }
}
