package com.bitirmeprojesi.trainerasistant.core.feedback

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.FormSeverity
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import com.bitirmeprojesi.trainerasistant.core.session.SessionPhase
import com.bitirmeprojesi.trainerasistant.core.session.SessionState

/**
 * Soylenecek tek bir sey.
 *
 * `:core` METIN URETMEZ — yalnizca NE soylenecegine karar verir. Metin `:app`
 * tarafinda `strings.xml`'den geliyor cunku dil kaynaklari Android'e ait ve
 * TR/EN ayrimi orada yasiyor. `:core` saf JVM kalir.
 */
sealed interface Cue {

    /** Form hatasi uyarisi. */
    data class Form(val error: FormError) : Cue

    /** Tekrar sayisi duyurusu. */
    data class RepCount(val count: Int) : Cue

    /** Kurulum koclugu — sayim baslamiyor ya da durdu. */
    data class Setup(val check: SetupCheck) : Cue

    /**
     * Onerilen dinlenme doldu — "hazir misin".
     *
     * Kacinci seti tasiyor cunku "3. sete hazir misin" cumlesi "hazir misin"dan
     * daha faydali: kullanici kacinci sette oldugunu bilmiyor, ekrani da
     * gormuyor.
     */
    data class RestOver(val nextSetIndex: Int) : Cue
}

/**
 * Ne zaman ne soylenecegine karar verir.
 *
 * NEDEN AYRI BIR SINIF:
 * Kural motoru "bu tekrarda kalca sarkti" der. Bunu KULLANICIYA SOYLEMEK ayri bir
 * problem: her tekrarda ayni seyi duymak koclugu gurultuye cevirir, ust uste binen
 * uyarilar anlasilmaz olur, ve kullanicinin dinleyebilecegi sure fiziksel olarak
 * sinirlidir — bir tekrar 2 saniye.
 *
 * UC KURAL:
 *
 * 1. **Tekrar basina en fazla bir cue.** Iki uyari ust uste soylenirse ikisi de
 *    anlasilmaz. Hangisinin soylenecegini oncelik belirler.
 *
 * 2. **Cooldown.** Ayni uyari [FormError.cooldownSeconds] gecmeden tekrarlanmaz.
 *    Kullanici duzeltmeye zaman bulmali; bir sonraki tekrarda ayni seyi duymak
 *    "seni dinlemiyorum" hissi verir.
 *
 * 3. **Emniyet cooldown'i BYPASS eder.** [FormSeverity.SAFETY] bel ve omuz icin
 *    gercek yaralanma riski. "Az once soyledim" bir sakatlanma gerekcesi degil.
 *
 * NEDEN SESLI KOCLUK ZORUNLU, EK OZELLIK DEGIL:
 * Kullanici sinav cekerken YERE BAKIYOR. Ekrandaki uyariyi goremez. Gorsel geri
 * bildirim ancak set bittikten sonra ise yarar — o da gec kalmis bir duzeltmedir.
 *
 * THREAD: Durum tutar, senkronize DEGILDIR. Tek thread'den cagrilmalidir.
 */
class FeedbackEngine(private val config: FeedbackConfig = FeedbackConfig()) {

    private val lastSpokenNanos = mutableMapOf<String, Long>()

    private var lastRepCount = 0
    private var lastCueRep = -1
    private var lastSetupNanos = 0L

    /**
     * "Hazir misin" bu dinlenme icin soylendi mi.
     *
     * KENAR TETIKLEME: `isComplete` sure dolduktan SONRAKI her karede `true`
     * kaliyor. Bayrak olmasaydi saniyede 15 kez "hazir misin" denirdi.
     */
    private var restAnnounced = false

    /**
     * Bu karede soylenecek sey — ya da sessizlik.
     *
     * @param timestampNanos Kare zaman damgasi (sensor saati, sistem saati DEGIL).
     * @return Soylenecek cue, ya da `null`. `null` cogu karede donen normal cevaptir.
     */
    fun update(state: SessionState, timestampNanos: Long): Cue? {
        // ★ DINLENME KURULUM KOCLUGUNDAN ONCE BAKILIYOR ★
        // Setler arasinda kullanici cogu zaman karenin disinda: su iciyor,
        // oturuyor. Kurulum kontrolu bunu "hatali kurulum" sanip her bes
        // saniyede "telefonu yan tarafina koy" dedirtirdi. Dinlenirken
        // soylenecek dogru sey hicbir sey; sure dolunca tek bir cumle.
        state.rest?.let { rest ->
            if (!rest.isComplete) {
                restAnnounced = false
                return null
            }
            if (!restAnnounced) {
                restAnnounced = true
                return Cue.RestOver(state.setIndex)
            }
            // "Hazir misin" dendi; artik yerine gecmesi icin kurulum koclugu
            // yeniden anlamli.
            if (!state.setup.isReady) return setupCue(state, timestampNanos)
            return null
        }
        restAnnounced = false

        // Kurulum bozuksa sayim durmus demektir. Kullanici bunu bilmezse
        // "neden saymiyor" diye bekler — ekrani da goremiyor.
        if (!state.setup.isReady) {
            return setupCue(state, timestampNanos)
        }

        if (state.phase != SessionPhase.COUNTING) return null

        val repChanged = state.repCount != lastRepCount
        if (repChanged) lastRepCount = state.repCount

        // Tekrar basina bir cue: ayni tekrar icin ikinci kez konusulmaz.
        if (lastCueRep == state.repCount) return null

        // FORM UYARISI SAYI DUYURUSUNU EZER.
        // Yanlis yapilan bir tekrarin duzeltilmeye ihtiyaci, dogru yapilan bir
        // tekrarin kutlanmaya ihtiyacindan fazla. Sayi zaten ekranda ve set
        // sonunda da soylenecek; kacirilan bir form hatasi ise tekrar etmeye
        // devam eder.
        state.formFindings.firstOrNull { canSpeak(it.error, timestampNanos) }?.let { finding ->
            mark(finding.error.name, timestampNanos)
            lastCueRep = state.repCount
            return Cue.Form(finding.error)
        }

        if (repChanged && config.announceRepCount) {
            lastCueRep = state.repCount
            return Cue.RepCount(state.repCount)
        }

        return null
    }

    /** Yeni set: sayac sifirlanir ama cooldown gecmisi KORUNUR (ayni kisi, ayni seans). */
    fun startNewSet() {
        lastRepCount = 0
        lastCueRep = -1
        // Elle baslatilan set dinlenmeyi bitirir; bir sonraki dinlenmenin
        // duyurusu yeniden yapilabilmeli.
        restAnnounced = false
    }

    fun reset() {
        lastSpokenNanos.clear()
        lastRepCount = 0
        lastCueRep = -1
        lastSetupNanos = 0L
        restAnnounced = false
    }

    // -----------------------------------------------------------------------

    private fun setupCue(state: SessionState, timestampNanos: Long): Cue? {
        val check = state.setup.primaryIssue ?: return null

        // Kurulum uyarisi kendi ritmine sahip: form hatasi gibi tekrara bagli
        // degil, cunku kurulum bozukken TEKRAR YOK. Zamana bagli tekrarlaniyor.
        if (lastSetupNanos != 0L) {
            val elapsed = (timestampNanos - lastSetupNanos) / NANOS_PER_SECOND
            if (elapsed < config.setupRepeatSeconds) return null
        }
        lastSetupNanos = timestampNanos
        return Cue.Setup(check)
    }

    private fun canSpeak(error: FormError, timestampNanos: Long): Boolean {
        // Emniyet uyarisi her zaman gecer.
        if (error.severity == FormSeverity.SAFETY) return true

        val last = lastSpokenNanos[error.name] ?: return true
        val elapsed = (timestampNanos - last) / NANOS_PER_SECOND
        return elapsed >= error.cooldownSeconds
    }

    private fun mark(key: String, timestampNanos: Long) {
        lastSpokenNanos[key] = timestampNanos
    }

    private companion object {
        const val NANOS_PER_SECOND = 1_000_000_000f
    }
}

data class FeedbackConfig(
    /**
     * Her tekrarda sayiyi sesli soyle.
     *
     * Kullanici yere baktigi icin ekrandaki sayaci goremiyor; sesli sayim
     * hem motivasyon hem de sistemin calistiginin kaniti.
     */
    val announceRepCount: Boolean = true,
    /** Kurulum uyarisi bu araliktan sik tekrarlanmaz. */
    val setupRepeatSeconds: Float = 5.0f,
)
