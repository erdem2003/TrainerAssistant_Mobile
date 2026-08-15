package com.bitirmeprojesi.trainerasistantmobile.ml

import android.content.Context
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.ml.ClassifierOutput
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClass
import com.bitirmeprojesi.trainerasistant.core.ml.PhaseClassifier
import com.bitirmeprojesi.trainerasistant.core.ml.PoseFeatures
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

private const val TAG = "TflitePhaseClassifier"

private const val MODEL_ASSET = "pose_classifier.tflite"
private const val META_ASSET = "pose_classifier_meta.json"

/**
 * Faz sinif landiricinin TFLite ile kosan hali.
 *
 * NEDEN `:app`'TE, `:core`'DA DEGIL:
 * `:core` saf JVM ve ucuncu parti bagimlilik almiyor (ADR 0008). TFLite bir Android
 * kutuphanesi. Bolum: `:core` sozlesmeyi tanimlar ([PhaseClassifier]), `:app` onu
 * kosturur. Boylece `:core` testleri emulatorsuz kosmaya devam ediyor.
 *
 * OLCEKLEME BURADA, CAGIRAN TARAFTA DEGIL:
 * Model standardize edilmis girdiyle egitildi. `mean`/`std` degerleri modelin
 * ayrilmaz parcasi ve modelin yaninda, ayni klasorde tasinan bir dosyadan okunuyor.
 * Cagiran tarafa birakmak iki yerde tutulan bir cift demek olurdu; biri guncellenip
 * digeri unutuldugunda model calismaya devam eder ama YANLIS tahmin uretir — sessiz
 * hatalarin en pahalisi.
 *
 * SIRA DOGRULANIYOR:
 * Metadata'daki sutun adlari [PoseFeatures.NAMES] ile karsilastiriliyor. Egitim
 * tarafinda sutun sirasi degisip Kotlin tarafi ayni kalirsa, model gecerli ama
 * anlamsiz sayilar uretir. Bunu ilk saniyede yakalamak icin yukleme HATA verir.
 *
 * THREAD: [Interpreter] senkronize degildir. Tek thread'den (analiz thread'i)
 * cagrilmalidir — boru hattinin geri kalaniyla ayni kisit.
 */
class TflitePhaseClassifier private constructor(
    private val interpreter: Interpreter,
    private val mean: FloatArray,
    private val std: FloatArray,
) : PhaseClassifier, Closeable {

    private val input = ByteBuffer.allocateDirect(PoseFeatures.SIZE * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())

    private val output = Array(1) { FloatArray(PhaseClass.entries.size) }

    override fun classify(features: FloatArray): ClassifierOutput? {
        if (features.size != PoseFeatures.SIZE) return null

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
        fun load(context: Context): TflitePhaseClassifier? = runCatching {
            val meta = JSONObject(
                context.assets.open(META_ASSET).bufferedReader().use { it.readText() }
            )

            verifyFeatureOrder(meta)
            verifyLabelOrder(meta)

            val scaler = meta.getJSONObject("scaler")
            val mean = scaler.getJSONArray("mean").toFloatArray()
            val std = scaler.getJSONArray("std").toFloatArray()
            require(mean.size == PoseFeatures.SIZE && std.size == PoseFeatures.SIZE) {
                "olcekleme boyutu ${mean.size}/${std.size}, beklenen ${PoseFeatures.SIZE}"
            }

            // Bellek esleme: model dosyasi kopyalanmadan dogrudan okunuyor.
            // `noCompress` ayari bunun icin gerekli (bkz. app/build.gradle.kts).
            val fd = context.assets.openFd(MODEL_ASSET)
            val buffer = fd.createInputStream().use { stream ->
                stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
            }

            val options = Interpreter.Options().apply {
                // 835 parametre icin tek thread fazlasiyla yeterli; ikinci bir
                // thread acmak analiz thread'iyle CPU yarisir ve FPS'i dusurur.
                numThreads = 1
            }

            TflitePhaseClassifier(Interpreter(buffer, options), mean, std)
        }.onFailure { Log.e(TAG, "model yuklenemedi — kural tabanli yola dusuluyor", it) }
            .getOrNull()

        private fun verifyFeatureOrder(meta: JSONObject) {
            val names = meta.getJSONArray("features")
            require(names.length() == PoseFeatures.NAMES.size) {
                "feature sayisi ${names.length()}, beklenen ${PoseFeatures.NAMES.size}"
            }
            for (i in PoseFeatures.NAMES.indices) {
                require(names.getString(i) == PoseFeatures.NAMES[i]) {
                    "feature sirasi uyusmuyor: model[$i]='${names.getString(i)}', " +
                        "kod[$i]='${PoseFeatures.NAMES[i]}'"
                }
            }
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
