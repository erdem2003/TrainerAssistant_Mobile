package com.bitirmeprojesi.trainerasistant.core.ml

/**
 * Duz metin agirliklardan kosan siniflandirici — JVM regresyon kosumu icin.
 *
 * NEDEN VAR:
 * Cihazda TFLite kosuyor ama `:core` saf JVM ve TFLite bir Android kutuphanesi.
 * Kayitli pose sekanslarini emulatorsuz oynatabilmek icin ayni agi bagimliliksiz
 * kosturan bir surum gerekiyor. Ag uc `Linear` + `ReLU` + `softmax`; forward pass
 * birkac satir.
 *
 * NEDEN TEST KAPSAMINDA, URUN KODUNDA DEGIL:
 * Uretimde tek bir cikarim yolu olmali. Iki implementasyon kalirsa biri
 * guncellenip digeri unutulur ve fark SESSIZ olur. Burasi yalnizca olcum araci.
 *
 * Ayni sayilari urettigi [PoseClassifierParityTest] ile kanitlaniyor — referans
 * degerler dogrudan TFLite'tan alindi.
 *
 * BICIM (`poseclf/1`, `export_mobile.py` uretir):
 * ```
 * poseclf/1
 * features:<ad,ad,...>
 * labels:<ad,ad,...>
 * mean:<sayi,...>
 * std:<sayi,...>
 * layer:<cikis>,<giris>,<relu|none>
 * w:<satir-oncelikli agirliklar>
 * b:<biaslar>
 * ```
 */
class PlainTextClassifier private constructor(
    private val mean: FloatArray,
    private val std: FloatArray,
    private val layers: List<Layer>,
) : PhaseClassifier {

    private class Layer(
        val outputs: Int,
        val inputs: Int,
        val weights: FloatArray,   // satir-oncelikli: [cikis][giris]
        val bias: FloatArray,
        val relu: Boolean,
    )

    override fun classify(features: FloatArray): ClassifierOutput? {
        if (features.size != mean.size) return null

        var activation = FloatArray(features.size) { (features[it] - mean[it]) / std[it] }
        if (activation.any { it.isNaN() || it.isInfinite() }) return null

        layers.forEach { layer ->
            val next = FloatArray(layer.outputs)
            for (o in 0 until layer.outputs) {
                var sum = layer.bias[o]
                val rowStart = o * layer.inputs
                for (i in 0 until layer.inputs) {
                    sum += layer.weights[rowStart + i] * activation[i]
                }
                next[o] = if (layer.relu && sum < 0f) 0f else sum
            }
            activation = next
        }

        return ClassifierOutput(softmax(activation))
    }

    /**
     * En buyugu cikarilarak hesaplaniyor: ham `exp` buyuk logit'lerde tasar.
     * Sonuc matematiksel olarak ayni.
     */
    private fun softmax(logits: FloatArray): FloatArray {
        val max = logits.max()
        val exp = FloatArray(logits.size) { kotlin.math.exp((logits[it] - max).toDouble()).toFloat() }
        val sum = exp.sum()
        return FloatArray(exp.size) { exp[it] / sum }
    }

    companion object {

        fun parse(text: String): PlainTextClassifier {
            val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
            require(lines.first() == "poseclf/1") { "Taninmayan baslik: ${lines.first()}" }

            var mean: FloatArray? = null
            var std: FloatArray? = null
            val layers = mutableListOf<Layer>()

            var pendingShape: Triple<Int, Int, Boolean>? = null
            var pendingWeights: FloatArray? = null

            lines.drop(1).forEach { line ->
                val key = line.substringBefore(':')
                val value = line.substringAfter(':')
                when (key) {
                    "features" -> require(value.split(',') == PoseFeatures.NAMES) {
                        "feature sirasi uyusmuyor: $value"
                    }
                    "labels" -> require(value.split(',') == PhaseClass.entries.map { it.name }) {
                        "sinif sirasi uyusmuyor: $value"
                    }
                    "mean" -> mean = value.toFloats()
                    "std" -> std = value.toFloats()
                    "layer" -> {
                        val parts = value.split(',')
                        pendingShape = Triple(parts[0].toInt(), parts[1].toInt(), parts[2] == "relu")
                    }
                    "w" -> pendingWeights = value.toFloats()
                    "b" -> {
                        val shape = requireNotNull(pendingShape) { "b, layer'dan once geldi" }
                        val weights = requireNotNull(pendingWeights) { "b, w'dan once geldi" }
                        require(weights.size == shape.first * shape.second) {
                            "agirlik sayisi ${weights.size}, beklenen ${shape.first * shape.second}"
                        }
                        layers += Layer(shape.first, shape.second, weights, value.toFloats(), shape.third)
                        pendingShape = null
                        pendingWeights = null
                    }
                }
            }

            return PlainTextClassifier(
                mean = requireNotNull(mean) { "mean yok" },
                std = requireNotNull(std) { "std yok" },
                layers = layers.also { require(it.isNotEmpty()) { "katman yok" } },
            )
        }

        /** Test kaynaklarindan yukler. */
        fun fromResources(name: String = "pose_classifier.txt"): PlainTextClassifier {
            val stream = requireNotNull(PlainTextClassifier::class.java.getResourceAsStream("/$name")) {
                "kaynak bulunamadi: $name"
            }
            return parse(stream.bufferedReader().use { it.readText() })
        }

        private fun String.toFloats() = split(',').map { it.trim().toFloat() }.toFloatArray()
    }
}
