package com.bitirmeprojesi.trainerasistant.core.feedback

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.FormSeverity
import com.bitirmeprojesi.trainerasistant.core.pose.RepState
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
    data class Form(
        val error: FormError,
        /**
         * Hata esigi ne kadar asildi — [CorrectionSeverity.SEVERE] ise cumle
         * daha sert olabilir ("cok daha asagi in" vs "biraz daha asagi in").
         * Varsayilan MILD: mevcut cagiranlar (testler, eski kod) bunu
         * belirtmeden `Cue.Form(error)` yazmaya devam edebilir.
         */
        val severity: CorrectionSeverity = CorrectionSeverity.MILD,
    ) : Cue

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

    /**
     * Set kapandi — kac tekrar, kac tanesi hatasiz.
     *
     * SAYI TEKRARI DEGIL: [RepCount] zaten setin son tekrarinda sayiyi soyledi.
     * Burada YENI bilgi olan "kac tanesi temizdi" var — bu, ozet karti acilmadan
     * once kullaniciya verilen tek kalite sinyali.
     */
    data class SetEnd(val repCount: Int, val cleanRepCount: Int) : Cue

    /**
     * Dinlenme geri sayimi — [RestOver]'DAN ONCE, son 3 saniyede bir kez soylenir.
     *
     * "3, 2, 1" — "baslayin" cumlesi YOK, o zaten [RestOver] ("hazir misin").
     * Ikisini de soylemek ayni ani iki kez anlatirdi.
     */
    data class RestCountdown(val secondsRemaining: Int) : Cue

    /**
     * Tempo koclugu — hareketin ICINDE, faz gecisinde soylenir.
     *
     * Yalnizca [FeedbackIntensity.DETAILED]'da acik (bkz. [FeedbackConfig]):
     * her tekrarda ekstra iki cumle eklemek varsayilan deneyimi gurultuye
     * cevirirdi. Yalnizca [RepState.DESCENDING] ve [RepState.ASCENDING]
     * tasinir — [RepState.TOP] "bekle" demek anlamsiz, [RepState.BOTTOM] bir
     * sure degil an, ayrica "tut" demek kullaniciyi gereksiz yere dipte
     * bekletebilir.
     */
    data class Tempo(val phase: RepState) : Cue

    /**
     * Motivasyon — [FeedbackConfig.motivationMilestoneStep] tekrarda bir.
     *
     * ★ NEDEN YALNIZCA KILOMETRE TASI, "REKOR" YA DA "HEDEFE KALAN" DEGIL ★
     * Ikisi de gecmis oturum verisi ya da kullanicinin belirledigi bir set
     * hedefi gerektirir; `SessionState` yalnizca BU oturumun verisini tasiyor
     * ve uygulamada su an "bu set icin hedef tekrar sayisi" diye bir kavram
     * yok (gunluk toplam hedef var ama o FARKLI bir sey — bir sette 8. tekrarda
     * "yarilandin" demek icin setin BASINDA bir hedef bilinmesi gerekir).
     * Bunu uydurmak yerine dogru olani yapip kapsam disi birakildi.
     */
    data class Motivation(val milestoneReps: Int) : Cue
}

/** [Cue.Form.severity] icin. */
enum class CorrectionSeverity { MILD, SEVERE }

/**
 * Sesli kocluk ne kadar konusur.
 *
 * `.claude/skills/android-realtime-cv/` §6: "kullanici feedback sikligini
 * ayarlayabilir (minimal/normal/detayli) — cooldown carpani olarak." Bu
 * sozlesme burada karsiligini buluyor; [Tempo] ve [RestCountdown] ayrica
 * yalnizca [DETAILED]'da acik (bkz. ilgili Cue dokumantasyonu).
 */
enum class FeedbackIntensity(internal val cooldownMultiplier: Float) {
    /** Yalnizca guvenlik + sayim. Cooldown'lar 2 kat uzun. */
    MINIMAL(2.0f),

    /** Varsayilan — mevcut davranis: form + kurulum + dinlenme + kilometre tasi. */
    NORMAL(1.0f),

    /** NORMAL + tempo koclugu + dinlenme geri sayimi. Cooldown'lar kisalir. */
    DETAILED(0.6f),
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
 * KURALLAR:
 *
 * 1. **Tekrar basina en fazla bir CEKIRDEK cue.** ([Form]/[RepCount]) Iki uyari
 *    ust uste soylenirse ikisi de anlasilmaz. Hangisinin soylenecegini oncelik
 *    belirler. Bu kural DEGISMEDI (bkz. asagidaki [update] — mevcut testler
 *    bunu dogruluyor).
 *
 * 2. **Cooldown.** Ayni uyari [FormError.cooldownSeconds] gecmeden tekrarlanmaz.
 *    Kullanici duzeltmeye zaman bulmali; bir sonraki tekrarda ayni seyi duymak
 *    "seni dinlemiyorum" hissi verir.
 *
 * 3. **Emniyet cooldown'i BYPASS eder.** [FormSeverity.SAFETY] bel ve omuz icin
 *    gercek yaralanma riski. "Az once soyledim" bir sakatlanma gerekcesi degil.
 *
 * 4. **YENI cue turleri (SetEnd disinda) birbirini BOGMAZ.** [Tempo],
 *    [Motivation], [RestCountdown] "cekirdek" degil, EK kocluk — aralarinda
 *    en az [FeedbackConfig.auxCooldownSeconds] pay birakilir. [Form]/[RepCount]/
 *    [Setup]/[RestOver] kendi mevcut ritmini KORUR, bu ek kapidan gecmez —
 *    degistirilirse mevcut, kanitlanmis davranis (ve onu dogrulayan testler)
 *    bozulurdu.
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
    /**
     * Son kurulum uyarısının zamanı; `null` = henüz söylenmedi. 0 bekçi değer
     * OLARAK KULLANILMAZ: zaman damgası 0 olan kareler (geçmişte kişisiz kareler
     * böyle geliyordu) kapıyı her karede açıyordu.
     */
    private var lastSetupNanos: Long? = null

    /**
     * "Hazir misin" bu dinlenme icin soylendi mi.
     *
     * KENAR TETIKLEME: `isComplete` sure dolduktan SONRAKI her karede `true`
     * kaliyor. Bayrak olmasaydi saniyede 15 kez "hazir misin" denirdi.
     */
    private var restAnnounced = false

    /** [Cue.RestCountdown] icin son duyurulan tam saniye — ayni saniye iki kez soylenmez. */
    private var lastCountdownSecond = -1

    /** [Cue.Tempo] icin son duyurulan faz — ayni faza girildiginde tekrar soylenmez. */
    private var lastTempoRepState: RepState? = null

    /** [Cue.Motivation] icin son duyurulan kilometre tasi (repCount degeri). */
    private var lastMotivationMilestone = 0

    /**
     * EN SON HERHANGI BIR cue konusuldugu an — yalnizca EK (aux) cue'lar
     * arasindaki bosluğu olcmek icin. Bkz. sinif dokumantasyonundaki kural 4.
     */
    private var lastAnyCueNanos = 0L

    /**
     * Bu karede soylenecek sey — ya da sessizlik.
     *
     * @param timestampNanos Kare zaman damgasi (sensor saati, sistem saati DEGIL).
     * @return Soylenecek cue, ya da `null`. `null` cogu karede donen normal cevaptir.
     */
    fun update(state: SessionState, timestampNanos: Long): Cue? {
        // ★ SET SONU HER SEYDEN ONCE ★
        // `justCompletedSet` (bkz. WorkoutSession) YALNIZCA BIR KARE dolu kalir
        // ve o karede `rest` de coktan dolu olabilir (set kapanir kapanmaz
        // dinlenme baslar) — bu yuzden asagidaki dinlenme dalindan ONCE
        // bakiliyor, yoksa bu tek kare kacirilirdi.
        state.completedSet?.let { set ->
            return speak(Cue.SetEnd(set.repCount, set.repCount - set.repsWithErrors), timestampNanos)
        }

        // ★ DINLENME KURULUM KOCLUGUNDAN ONCE BAKILIYOR ★
        // Setler arasinda kullanici cogu zaman karenin disinda: su iciyor,
        // oturuyor. Kurulum kontrolu bunu "hatali kurulum" sanip her bes
        // saniyede "telefonu yan tarafina koy" dedirtirdi. Dinlenirken
        // soylenecek dogru sey hicbir sey; sure dolunca tek bir cumle.
        state.rest?.let { rest ->
            if (!rest.isComplete) {
                restAnnounced = false
                // Yalnizca DETAILED'da ve yalnizca son 3 saniyede, saniye
                // basina bir kez. `ceil` kullaniliyor: 2.3 sn kala "3" degil "3"
                // degil aslinda "3" (ceil(2.3)=3) — kullanicinin duydugu sayi
                // her zaman kalan tam saniyeden BUYUK ya da esit olmali, yoksa
                // "1" dedikten sonra hala 1.4 saniye beklemis olurdu.
                if (config.intensity == FeedbackIntensity.DETAILED) {
                    val whole = kotlin.math.ceil(rest.remainingSeconds).toInt()
                    if (whole in 1..3 && whole != lastCountdownSecond) {
                        lastCountdownSecond = whole
                        return speakAux(Cue.RestCountdown(whole), timestampNanos)
                    }
                }
                return null
            }
            if (!restAnnounced) {
                restAnnounced = true
                lastCountdownSecond = -1
                return speak(Cue.RestOver(state.setIndex), timestampNanos)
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
            lastTempoRepState = null
            return setupCue(state, timestampNanos)
        }

        if (state.phase != SessionPhase.COUNTING) return null

        val repChanged = state.repCount != lastRepCount
        if (repChanged) lastRepCount = state.repCount

        // ★ TEMPO — CEKIRDEK GECIDIN DISINDA ★
        // Faz gecisi rep SONUNDAN farkli bir andir (`state.repCount` henuz
        // artmadi), bu yuzden `lastCueRep` kapisina TABI DEGIL — kendi ayri
        // durumunu tutuyor ve yalnizca aux-cooldown'a bagli.
        if (config.intensity == FeedbackIntensity.DETAILED) {
            tempoCue(state, timestampNanos)?.let { return it }
        }

        // Tekrar basina bir CEKIRDEK cue: ayni tekrar icin ikinci kez konusulmaz.
        if (lastCueRep == state.repCount) return null

        // FORM UYARISI SAYI DUYURUSUNU EZER.
        // Yanlis yapilan bir tekrarin duzeltilmeye ihtiyaci, dogru yapilan bir
        // tekrarin kutlanmaya ihtiyacindan fazla. Sayi zaten ekranda ve set
        // sonunda da soylenecek; kacirilan bir form hatasi ise tekrar etmeye
        // devam eder.
        state.formFindings.firstOrNull { canSpeak(it.error, timestampNanos) }?.let { finding ->
            mark(finding.error.name, timestampNanos)
            lastCueRep = state.repCount
            val severity = if (finding.magnitude >= finding.error.severeMagnitudeThreshold) {
                CorrectionSeverity.SEVERE
            } else {
                CorrectionSeverity.MILD
            }
            return speak(Cue.Form(finding.error, severity), timestampNanos)
        }

        if (repChanged && config.announceRepCount) {
            lastCueRep = state.repCount

            // ★ MOTIVASYON — SAYI CUE'SUNUN YERINE GECER, USTUNE BINMEZ ★
            // Ayni tekrarda hem "10" hem "10 tekrar, harika gidiyorsun" demek
            // kural 1'i (tekrar basina tek cekirdek cue) cignerdi. Kilometre
            // tasindaysa motivasyon SAYININ YERINE gecer — sayi zaten CUMLENIN
            // ICINDE soylenir (bkz. VoiceCoach), bilgi kaybolmaz.
            if (config.intensity != FeedbackIntensity.MINIMAL &&
                state.repCount > 0 &&
                state.repCount % config.motivationMilestoneStep == 0 &&
                state.repCount != lastMotivationMilestone
            ) {
                lastMotivationMilestone = state.repCount
                return speak(Cue.Motivation(state.repCount), timestampNanos)
            }

            return speak(Cue.RepCount(state.repCount), timestampNanos)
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
        lastCountdownSecond = -1
        lastTempoRepState = null
        lastMotivationMilestone = 0
    }

    fun reset() {
        lastSpokenNanos.clear()
        lastRepCount = 0
        lastCueRep = -1
        lastSetupNanos = null
        restAnnounced = false
        lastCountdownSecond = -1
        lastTempoRepState = null
        lastMotivationMilestone = 0
        lastAnyCueNanos = 0L
    }

    // -----------------------------------------------------------------------

    private fun setupCue(state: SessionState, timestampNanos: Long): Cue? {
        val check = state.setup.primaryIssue ?: return null

        // Kurulum uyarisi kendi ritmine sahip: form hatasi gibi tekrara bagli
        // degil, cunku kurulum bozukken TEKRAR YOK. Zamana bagli tekrarlaniyor.
        lastSetupNanos?.let { last ->
            val elapsed = (timestampNanos - last) / NANOS_PER_SECOND
            if (elapsed < config.setupRepeatSeconds * config.intensity.cooldownMultiplier) return null
        }
        lastSetupNanos = timestampNanos
        return speak(Cue.Setup(check), timestampNanos)
    }

    /**
     * Faz gecisinde tempo cue'su — yalnizca [RepState.DESCENDING] ve
     * [RepState.ASCENDING]'e GIRISTE, aux-cooldown'a tabi.
     */
    private fun tempoCue(state: SessionState, timestampNanos: Long): Cue? {
        val current = state.repState
        if (current == lastTempoRepState) return null

        val shouldAnnounce = current == RepState.DESCENDING || current == RepState.ASCENDING
        // Durum degisti ama soylenecek bir sey yoksa (ör. TOP/BOTTOM'a girildi)
        // yine de takip guncellenir — yoksa BOTTOM'dan gecip tekrar ASCENDING'e
        // girildiginde "ayni faz" sanilip atlanirdi.
        lastTempoRepState = current
        if (!shouldAnnounce) return null

        return speakAux(Cue.Tempo(current), timestampNanos)
    }

    private fun canSpeak(error: FormError, timestampNanos: Long): Boolean {
        // Emniyet uyarisi her zaman gecer.
        if (error.severity == FormSeverity.SAFETY) return true

        val last = lastSpokenNanos[error.name] ?: return true
        val elapsed = (timestampNanos - last) / NANOS_PER_SECOND
        return elapsed >= error.cooldownSeconds * config.intensity.cooldownMultiplier
    }

    private fun mark(key: String, timestampNanos: Long) {
        lastSpokenNanos[key] = timestampNanos
    }

    /** Cekirdek cue: kendi mevcut kapisindan gecti, sadece "en son konusulan" izini guncelle. */
    private fun speak(cue: Cue, timestampNanos: Long): Cue {
        lastAnyCueNanos = timestampNanos
        return cue
    }

    /**
     * EK (aux) cue: [FeedbackConfig.auxCooldownSeconds] boyunca baska HICBIR
     * cue konusulmadiysa gecer — kural 4.
     */
    private fun speakAux(cue: Cue, timestampNanos: Long): Cue? {
        if (lastAnyCueNanos != 0L) {
            val elapsed = (timestampNanos - lastAnyCueNanos) / NANOS_PER_SECOND
            if (elapsed < config.auxCooldownSeconds) return null
        }
        lastAnyCueNanos = timestampNanos
        return cue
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
    /** Kurulum uyarisi bu araliktan sik tekrarlanmaz (yogunluk carpani uygulanir). */
    val setupRepeatSeconds: Float = 5.0f,
    /** Bkz. [FeedbackIntensity]. */
    val intensity: FeedbackIntensity = FeedbackIntensity.NORMAL,
    /**
     * EK (aux — [Cue.Tempo]/[Cue.Motivation]/[Cue.RestCountdown]) cue'lar
     * arasindaki EN AZ bosluk. `.claude/skills/android-realtime-cv/` §6:
     * "herhangi bir cue icin min 2.5 sn". CEKIRDEK cue'lara ([Cue.Form]/
     * [Cue.RepCount]/[Cue.Setup]/[Cue.RestOver]) UYGULANMAZ — bkz. sinif
     * dokumantasyonundaki kural 4.
     */
    val auxCooldownSeconds: Float = 2.5f,
    /** [Cue.Motivation] kac tekrarda bir soylenir. */
    val motivationMilestoneStep: Int = 5,
)
