package com.bitirmeprojesi.trainerasistant.core.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * JVM siniflandiricisi cihazdaki TFLite ile AYNI sayilari uretiyor mu?
 *
 * NEDEN BU TEST OLMADAN REGRESYON KOSUMU ANLAMSIZ:
 * Regresyon kosumu (`ReplayToolTest`) kayitli sekanslari JVM'de oynatip tekrar
 * sayimini olcuyor ve ADIM 17'deki esikler ona gore kalibre edilecek. JVM'deki
 * ag cihazdakinden farkli sayilar uretiyorsa, kalibre edilen sey CIHAZDAKI SISTEM
 * DEGILDIR — ve bu fark fark edilmeden ilerlemek, sonraki her olcumu bozar.
 *
 * Referans degerler `trainer_ann/gen_reference.py` tarafindan DOGRUDAN TFLite
 * yorumlayicisindan alindi; her siniftan 20 gercek kare. Rastgele girdi
 * kullanilmiyor: ReLU'nun olu bolgesinde kalan sayilar farki gizleyebilir.
 *
 * TOLERANS:
 * Olasilik farki 1e-5. Python tarafinda PyTorch/ONNX/Keras/TFLite arasindaki en
 * buyuk fark 1.8e-7'ydi; buradaki pay float toplama SIRASI farkindan geliyor
 * (XNNPACK vektorize toplarken, Kotlin duz dongu ile).
 */
class PoseClassifierParityTest {

    private val tolerance = 1e-5f

    private class Reference(val features: FloatArray, val expected: FloatArray)

    private fun loadReferences(): List<Reference> {
        val stream = requireNotNull(javaClass.getResourceAsStream("/reference_vectors.txt")) {
            "reference_vectors.txt yok — gen_reference.py calistirilmali"
        }
        val lines = stream.bufferedReader().use { it.readText() }
            .lineSequence().filter { it.isNotBlank() }.toList()

        require(lines.first() == "poseclf-ref/1") { "Taninmayan baslik: ${lines.first()}" }

        return lines.drop(1).map { line ->
            val (input, output) = line.split(';')
            Reference(
                features = input.split(',').map { it.toFloat() }.toFloatArray(),
                expected = output.split(',').map { it.toFloat() }.toFloatArray(),
            )
        }
    }

    @Test
    fun `JVM ve TFLite ayni olasiliklari uretir`() {
        val classifier = PlainTextClassifier.fromResources()
        val references = loadReferences()

        assertTrue("referans vektor yok", references.isNotEmpty())

        var worst = 0f
        var worstIndex = -1

        references.forEachIndexed { index, reference ->
            val output = requireNotNull(classifier.classify(reference.features)) {
                "vektor $index icin cikti uretilemedi"
            }
            reference.expected.indices.forEach { i ->
                val diff = abs(output.probabilities[i] - reference.expected[i])
                if (diff > worst) {
                    worst = diff
                    worstIndex = index
                }
            }
        }

        assertTrue(
            "en buyuk fark $worst (vektor $worstIndex), tolerans $tolerance",
            worst < tolerance,
        )
    }

    @Test
    fun `secilen sinif her vektorde ayni`() {
        // Olasilik farki toleransin altinda olsa bile karar degisirse sistem
        // farkli davranir. Asil onemli olan bu.
        val classifier = PlainTextClassifier.fromResources()

        loadReferences().forEachIndexed { index, reference ->
            val output = requireNotNull(classifier.classify(reference.features))
            val expectedBest = reference.expected.indices.maxBy { reference.expected[it] }
            assertEquals(
                "vektor $index icin sinif farkli",
                PhaseClass.entries[expectedBest],
                output.best,
            )
        }
    }

    @Test
    fun `olasiliklar toplami bir`() {
        val classifier = PlainTextClassifier.fromResources()

        loadReferences().forEach { reference ->
            val output = requireNotNull(classifier.classify(reference.features))
            assertEquals(1.0f, output.probabilities.sum(), 1e-5f)
        }
    }

    @Test
    fun `feature sirasi degisirse yukleme HATA verir`() {
        // Egitim tarafinda sutun sirasi degisip Kotlin ayni kalirsa model gecerli
        // ama anlamsiz sayilar uretir. Sessiz kalmasi kabul edilemez.
        val bozuk = """
            poseclf/1
            features:elbow_angle,hip_angle
            labels:TOP,BOTTOM,NOT_PUSHUP
            mean:0,0
            std:1,1
            layer:3,2,none
            w:1,0,0,1,0,0
            b:0,0,0
        """.trimIndent()

        val hata = runCatching { PlainTextClassifier.parse(bozuk) }.exceptionOrNull()
        assertTrue("sira uyusmazligi yakalanmali", hata is IllegalArgumentException)
    }
}
