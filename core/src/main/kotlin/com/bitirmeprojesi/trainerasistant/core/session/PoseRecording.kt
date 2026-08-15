package com.bitirmeprojesi.trainerasistant.core.session

import com.bitirmeprojesi.trainerasistant.core.pose.Landmark
import com.bitirmeprojesi.trainerasistant.core.pose.LandmarkType
import com.bitirmeprojesi.trainerasistant.core.pose.PoseFrame

/**
 * Pose sekansi kayit formati — gercek bir seti tekrar tekrar oynatabilmek icin.
 *
 * NEDEN VAR:
 * Dogrulama kriterimiz "gercek sette rep sayimi >= %98". Ama fiziksel bir seti ayni
 * sekilde tekrar yapmak imkansizdir. Bir esigi degistirdigimizde sonucun iyilesip
 * iyilesmedigini soyleyemeyiz, cunku karsilastirilacak sabit bir girdi yoktur.
 *
 * Cozum: gercek setin landmark sekansini kaydet, sonra JVM testinde boru hattindan
 * gecir. "10 tekrar yaptim, sistem 10 saydi" olcumu bir kere alinir ve REGRESYON
 * TESTINE donusur. ADIM 17'deki form kurallarini kalibre etmek bu olmadan korlemesine
 * olurdu.
 *
 * NEDEN GORUNTU DEGIL LANDMARK KAYDEDILIYOR:
 * ADR 0002 geregi goruntu cihazdan cikmaz. Landmark dizisi zaten analiz icin yeterli
 * ve dosya boyutu binlerce kat kucuk. Ustelik ML Kit'i tekrar calistirmadan test
 * kosuluyor, yani testler saniyeler icinde bitiyor.
 *
 * NEDEN KENDI FORMATI:
 * JSON kutuphanesi eklemek yeni bir dependency demek. Format basit ve sabit; duz
 * metin satirlari yeterli. `:core` saf JVM kalir.
 *
 * FORMAT:
 * ```
 * poserec/1
 * <timestampNanos>;<imageWidth>;<imageHeight>;TYPE,x,y,likelihood|TYPE,x,y,likelihood|...
 * ```
 * Landmark'i olmayan frame'de son alan bostur. Sayilar `Float.toString()` ile
 * yaziliyor — locale bagimsizdir (Turkce locale'de virgullu ondalik uretmez).
 */
object PoseRecording {

    const val HEADER = "poserec/1"

    private const val FIELD_SEPARATOR = ';'
    private const val LANDMARK_SEPARATOR = '|'
    private const val VALUE_SEPARATOR = ','

    /** Tek bir frame'i satira cevirir. */
    fun encodeFrame(frame: PoseFrame): String {
        val landmarks = frame.landmarks.entries.joinToString(LANDMARK_SEPARATOR.toString()) { (type, mark) ->
            "${type.name}$VALUE_SEPARATOR${mark.x}$VALUE_SEPARATOR${mark.y}$VALUE_SEPARATOR${mark.likelihood}"
        }
        return listOf(
            frame.timestampNanos.toString(),
            frame.imageWidth.toString(),
            frame.imageHeight.toString(),
            landmarks,
        ).joinToString(FIELD_SEPARATOR.toString())
    }

    /**
     * Satiri frame'e cevirir.
     *
     * @throws IllegalArgumentException Satir bozuksa. Sessizce atlamak yerine
     *   patliyoruz: bozuk bir kaydi kismen okumak, testin neyi olctugunu belirsiz kilar.
     */
    fun decodeFrame(line: String): PoseFrame {
        val fields = line.split(FIELD_SEPARATOR)
        require(fields.size == 4) {
            "Bozuk satir: 4 alan bekleniyordu, ${fields.size} bulundu -> $line"
        }

        val landmarks = if (fields[3].isEmpty()) {
            emptyMap()
        } else {
            fields[3].split(LANDMARK_SEPARATOR).associate { chunk ->
                val parts = chunk.split(VALUE_SEPARATOR)
                require(parts.size == 4) { "Bozuk landmark: $chunk" }
                val type = requireNotNull(LandmarkType.entries.find { it.name == parts[0] }) {
                    "Bilinmeyen landmark tipi: ${parts[0]}"
                }
                type to Landmark(
                    x = parts[1].toFloat(),
                    y = parts[2].toFloat(),
                    likelihood = parts[3].toFloat(),
                )
            }
        }

        return PoseFrame(
            landmarks = landmarks,
            imageWidth = fields[1].toInt(),
            imageHeight = fields[2].toInt(),
            timestampNanos = fields[0].toLong(),
        )
    }

    /** Basliktan itibaren tam kayit uretir. */
    fun encode(frames: List<PoseFrame>): List<String> =
        listOf(HEADER) + frames.map(::encodeFrame)

    /**
     * Tam kaydi okur. Bos satirlar atlanir (dosya sonu yeni satiri).
     *
     * @throws IllegalArgumentException Baslik yoksa veya surum taninmiyorsa.
     */
    fun decode(lines: List<String>): List<PoseFrame> {
        val content = lines.filter { it.isNotBlank() }
        require(content.isNotEmpty()) { "Bos kayit" }
        require(content.first() == HEADER) {
            "Taninmayan kayit basligi: '${content.first()}' (beklenen '$HEADER')"
        }
        return content.drop(1).map(::decodeFrame)
    }
}
