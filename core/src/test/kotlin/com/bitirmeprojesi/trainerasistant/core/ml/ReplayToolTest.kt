package com.bitirmeprojesi.trainerasistant.core.ml

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.session.PoseRecording
import com.bitirmeprojesi.trainerasistant.core.session.WorkoutSession
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Kayitli pose sekanslarini tam boru hattindan gecirip TEKRAR SAYIMINI olcer.
 * Test degil, OLCUM ARACI.
 *
 * NEDEN VAR — `PoseRecording`'de yazili olan gerekce:
 * "Bir esigi degistirdigimizde sonucun iyilesip iyilesmedigini soyleyemeyiz, cunku
 * karsilastirilacak sabit bir girdi yoktur." ADIM 17 bastan sona esik kalibrasyonu;
 * bu olcum olmadan her degisiklikte telefonu elde tutup "iyi oldu galiba" demek
 * gerekirdi.
 *
 * NEDEN SAYIM DOGRULUGU BAGIMSIZ BIR OLCUM:
 * Modelin egitildigi etiketler kural motorundan geldi, yani sinif dogrulugu
 * ogretmenini taklit etme becerisini olcuyor. Tekrar sayimi oyle degil: veri
 * setindeki klipler TEK TEKRARLIK, dogru cevap etiketlerden degil videonun ne
 * oldugundan geliyor. Sinav klibi -> 1, sinav degil -> 0.
 *
 * Cihazdaki TFLite yerine [PlainTextClassifier] kosuyor; ikisinin ayni sayilari
 * urettigi [PoseClassifierParityTest] ile kanitli.
 *
 * KULLANIM:
 * ```
 * ./gradlew :core:test --tests "*ReplayToolTest*" \
 *     -Dposerec.dir=C:/Users/user/Desktop/trainer_ann/poserec
 * ```
 * Sistem ozelligi verilmezse atlanir; normal test kosusu etkilenmez.
 */
class ReplayToolTest {

    private val blockedFrames = mutableMapOf<String, Int>()
    private val torsoLengths = mutableListOf<Float>()
    private val widthRatios = mutableListOf<Float>()
    // Form bulgulari klasor bazinda: correct/wrong ayrimi esiklerin dogrulamasi.
    private val formByFolder = mutableMapOf<String, MutableMap<FormError, Int>>()
    private val repsByFolder = mutableMapOf<String, Int>()
    private val inclinations = mutableListOf<Float>()

    private class Result(
        val source: String,
        val expected: Int,
        val counted: Int,
        val rejected: Int,
        val frames: Int,
        val notPushUpFrames: Int,
        /**
         * Kaydin analiz edilebilir olup olmadigi.
         *
         * NEDEN AYRI RAPORLANIYOR:
         * Veri setindeki bazi videolar UST GOVDE KIRPIK — diz ve ayak bilegi guveni
         * 0.05 civarinda, yani bacaklar kadrajda yok. Bu kayitlarda saymayi
         * REDDETMEK dogru davranistir; "1 bekleniyordu, 0 sayildi" diye hata yazmak
         * olcumu yanlis yone cevirir.
         *
         * Karar `SequenceLabeler`'in kendi kapisiyla veriliyor (>= %60 gecerli kare),
         * yani veri seti hangi kayitlari kabul ettiyse burada da o kural isliyor.
         */
        val analyzable: Boolean,
    ) {
        val ok get() = counted == expected
    }

    @Test
    fun `kayitlari oynat ve tekrar sayimini olc`() {
        val dir = System.getProperty("poserec.dir")
        assumeTrue("poserec.dir verilmedi — arac atlaniyor", dir != null)

        val classifier = PlainTextClassifier.fromResources()
        val results = mutableListOf<Result>()

        File(dir!!).listFiles { f -> f.isDirectory }?.sortedBy { it.name }?.forEach { folder ->
            // Beklenen tekrar sayisi KLASOR ADINDAN: klipler tek tekrarlik.
            val expected = if (folder.name == "not_push_up") 0 else 1

            folder.listFiles { f -> f.extension == "poserec" }?.sortedBy { it.name }?.forEach { file ->
                val frames = runCatching { PoseRecording.decode(file.readLines()) }.getOrNull()
                    ?: return@forEach
                if (frames.isEmpty()) return@forEach

                val session = WorkoutSession(classifier = classifier)
                var rejected = 0
                var notPushUp = 0
                var onceki: List<com.bitirmeprojesi.trainerasistant.core.pose.FormFinding>? = null

                frames.forEach { frame ->
                    val state = session.update(frame, fps = SAMPLE_FPS)
                    if (state.classifierOutput?.best == PhaseClass.NOT_PUSHUP) notPushUp++
                    state.lastRep?.takeIf { !it.isCounted }?.let { rejected++ }
                    if (state.formFindings.isNotEmpty() && state.formFindings !== onceki) {
                        onceki = state.formFindings
                        repsByFolder[folder.name] = (repsByFolder[folder.name] ?: 0) + 1
                        state.formFindings.forEach { f ->
                            val map = formByFolder.getOrPut(folder.name) { mutableMapOf() }
                            map[f.error] = (map[f.error] ?: 0) + 1
                        }
                    }

                    // Hangi kurulum kapisi kac karede kapali? Sayimin hic
                    // baslamamasinin sebebi genelde model degil, bu kapilar.
                    val issue = state.setup.primaryIssue?.name ?: "HAZIR"
                    blockedFrames[issue] = (blockedFrames[issue] ?: 0) + 1
                    state.setup.torsoLength?.let { torsoLengths += it }
                    state.setup.shoulderWidthRatio?.let { widthRatios += it }
                    state.setup.torsoInclination?.let { inclinations += it }
                }

                val last = session.update(frames.last(), fps = SAMPLE_FPS)
                val source = "${folder.name}/${file.nameWithoutExtension}"
                val declared = if (folder.name == "not_push_up") {
                    RecordingClass.NOT_PUSH_UP
                } else {
                    RecordingClass.PUSH_UP
                }

                results += Result(
                    source = source,
                    expected = expected,
                    counted = last.repCount,
                    rejected = rejected,
                    frames = frames.size,
                    notPushUpFrames = notPushUp,
                    analyzable = SequenceLabeler.label(frames, source, declared).report.accepted,
                )
            }
        }

        report(results)
        System.getProperty("trace")?.let { trace(it, classifier) }
    }

    /**
     * Tek bir kaydin faz sinyali izi. "Neden saymadi" sorusu ancak buna bakarak
     * cevaplanir — toplu sayilar sorunun VARLIGINI gosterir, yerini gostermez.
     */
    private fun trace(source: String, classifier: PhaseClassifier) {
        val dir = System.getProperty("poserec.dir") ?: return
        val file = File(dir, "$source.poserec")
        if (!file.exists()) {
            println("iz alinamadi, dosya yok: ${file.absolutePath}")
            return
        }

        val frames = PoseRecording.decode(file.readLines())
        val session = WorkoutSession(classifier = classifier)

        println()
        println("=".repeat(78))
        println("IZ: $source   (${frames.size} kare)")
        println("=".repeat(78))
        println("kare  p       durum        rep  sinif        kurulum")

        frames.forEachIndexed { index, frame ->
            val s = session.update(frame, fps = SAMPLE_FPS)
            val p = s.phaseSignal
            val bar = if (p == null) "   --   " else {
                val slot = (p * 20).toInt().coerceIn(0, 20)
                " ".repeat(slot) + "*"
            }
            println(
                "%4d  %-6s %-12s %-4d %-12s %s%s".format(
                    index,
                    p?.let { "%.2f".format(it) } ?: "--",
                    s.repState,
                    s.repCount,
                    s.classifierOutput?.best ?: "--",
                    if (s.setup.isReady) "OK" else "EKSIK:${s.setup.primaryIssue}",
                    bar,
                )
            )
        }
    }

    private fun report(results: List<Result>) {
        println()
        println("=".repeat(78))
        println("TEKRAR SAYIMI REGRESYONU  —  ${results.size} kayit")
        println("=".repeat(78))

        val analiz = results.filter { it.analyzable }
        val analizDisi = results.filterNot { it.analyzable }

        val hatali = analiz.filterNot { it.ok }
        if (hatali.isNotEmpty()) {
            println()
            println("HATALI SAYILANLAR (analiz edilebilir kayitlar):")
            hatali.sortedBy { it.source }.forEach { r ->
                println(
                    "  %-40s beklenen %d  sayilan %-3d kare %4d  NOT_PUSHUP %%%d".format(
                        r.source, r.expected, r.counted, r.frames,
                        r.notPushUpFrames * 100 / r.frames.coerceAtLeast(1),
                    )
                )
            }
        }

        println()
        println("SINIF BAZINDA (analiz edilebilir kayitlar):")
        analiz.groupBy { it.source.substringBefore('/') }.toSortedMap().forEach { (folder, rows) ->
            val dogru = rows.count { it.ok }
            println(
                "  %-20s %3d / %-3d  (%%%d)   fazla sayan %d   eksik sayan %d".format(
                    folder, dogru, rows.size, dogru * 100 / rows.size,
                    rows.count { it.counted > it.expected },
                    rows.count { it.counted < it.expected },
                )
            )
        }

        val dogru = analiz.count { it.ok }
        println()
        println("TOPLAM: %d / %d  (%%%.1f)".format(dogru, analiz.size, 100.0 * dogru / analiz.size))
        println("Yol haritasi cikis kriteri: >= %98")

        // Analiz edilemeyen kayitlarda dogru davranis SAYMAMAKTIR: bacaklari
        // kadraj disinda kalan bir videoda push-up dogrulanamaz.
        val yanlisSayan = analizDisi.count { it.counted > 0 }
        println()
        println("ANALIZ EDILEMEYEN: %d kayit (bacaklar kadraj disi vb.)".format(analizDisi.size))
        println("  bunlarda dogru davranis saymamak — sayan: %d".format(yanlisSayan))

        if (formByFolder.isNotEmpty()) {
            println()
            println("FORM BULGULARI — esiklerin correct/wrong ayrimi:")
            println("  %-22s %s".format("hata", FORM_FOLDERS.joinToString("  ") { "%16s".format(it) }))
            FormError.entries.forEach { err ->
                val hucreler = FORM_FOLDERS.map { folder ->
                    val n = formByFolder[folder]?.get(err) ?: 0
                    val toplam = repsByFolder[folder] ?: 0
                    if (toplam == 0) "%16s".format("-") else "%16s".format(
                        "%d (%%%d)".format(n, n * 100 / toplam))
                }
                println("  %-22s %s".format(err.name, hucreler.joinToString("  ")))
            }
            println("  %-22s %s".format("(bulgulu tekrar)",
                FORM_FOLDERS.joinToString("  ") { "%16d".format(repsByFolder[it] ?: 0) }))
            println()
            println("  BEKLENTI: wrong sutunu correct'ten BELIRGIN yuksek olmali.")
            println("  Degilse esikler ayirt etmiyor demektir (tuning_status hala initial).")
        }

        println()
        println("KURULUM KAPILARI — hangi kapi kac karede kapali:")
        val toplamKare = blockedFrames.values.sum().coerceAtLeast(1)
        blockedFrames.entries.sortedByDescending { it.value }.forEach { (issue, count) ->
            println("  %-22s %6d  %%%d".format(issue, count, count * 100 / toplamKare))
        }

        if (torsoLengths.isNotEmpty()) {
            val sorted = torsoLengths.sorted()
            fun q(p: Double) = sorted[(p * (sorted.size - 1)).toInt()]
            println()
            println("TORSO UZUNLUGU dagilimi (kurulum esigi: 0.12 - 0.45):")
            println("  %%5=%.3f  %%25=%.3f  medyan=%.3f  %%75=%.3f  %%95=%.3f".format(
                q(0.05), q(0.25), q(0.50), q(0.75), q(0.95)))
            println("  esik disinda kalan: %%%d".format(
                sorted.count { it < 0.09f || it > 0.55f } * 100 / sorted.size))
        }

        if (widthRatios.isNotEmpty()) {
            val w = widthRatios.sorted()
            fun qw(p: Double) = w[(p * (w.size - 1)).toInt()]
            println()
            println("OMUZ GENISLIK ORANI (SIDE < 0.35, belirsiz 0.35-0.60, FRONT > 0.60):")
            println("  %%5=%.3f  %%25=%.3f  medyan=%.3f  %%75=%.3f  %%95=%.3f".format(
                qw(0.05), qw(0.25), qw(0.50), qw(0.75), qw(0.95)))
            println("  SIDE %%%d   belirsiz %%%d   FRONT %%%d".format(
                w.count { it < 0.35f } * 100 / w.size,
                w.count { it in 0.35f..0.60f } * 100 / w.size,
                w.count { it > 0.60f } * 100 / w.size))
        }

        if (inclinations.isNotEmpty()) {
            val inc = inclinations.sorted()
            fun qi(p: Double) = inc[(p * (inc.size - 1)).toInt()]
            println()
            println("GOVDE EGIMI (IN_POSITION esigi: < 35):")
            println("  %%5=%.1f  medyan=%.1f  %%75=%.1f  %%95=%.1f   esik ustu %%%d".format(
                qi(0.05), qi(0.50), qi(0.75), qi(0.95),
                inc.count { it >= 35f } * 100 / inc.size))
        }
        println("=".repeat(78))
    }

    private companion object {
        /** `extract_poserec.py` bu hizda ornekledi. */
        const val SAMPLE_FPS = 15.0

        val FORM_FOLDERS = listOf("push_up_correct", "push_up_wrong")
    }
}
