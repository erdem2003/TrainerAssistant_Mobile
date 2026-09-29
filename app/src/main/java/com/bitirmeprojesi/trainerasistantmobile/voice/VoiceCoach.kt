package com.bitirmeprojesi.trainerasistantmobile.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.feedback.CorrectionSeverity
import com.bitirmeprojesi.trainerasistant.core.feedback.Cue
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.PositionFeature
import com.bitirmeprojesi.trainerasistant.core.pose.RepState
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.R
import java.io.Closeable
import java.util.Locale

private const val TAG = "VoiceCoach"

/** Cok dilli oldugu bilinen motor; varsayilan destekle­mezse ilk denenecek. */
private const val GOOGLE_TTS = "com.google.android.tts"

/** Hiz sinirlari — disina cikinca anlasilirlik hizla bozuluyor. */
private const val MIN_RATE = 0.8f
private const val MAX_RATE = 2.0f

/** Sayilar mesajlardan bu kadar hizli okunur. */
private const val COUNT_RATE_BOOST = 1.15f

/** Secilebilir hizlar. */
private val RATE_STEPS = listOf(1.0f, 1.25f, 1.5f, 1.75f)

/**
 * Sistem TTS motorundaki secilebilir bir ses — Ayarlar ekraninda listelenir.
 *
 * `name` motora geri verilecek HAM kimlik (`Voice.getName()`); `label` ekranda
 * gosterilen insan-okunur karsiligi (yerel adi varsa o, yoksa yerel kodu).
 */
data class VoiceOption(val name: String, val label: String)

/**
 * [Cue]'yu sese cevirir.
 *
 * NEDEN `:app`'TE:
 * `TextToSpeech` bir Android servisi ve metinler `strings.xml`'den geliyor.
 * `:core` saf JVM kalir ve yalnizca NE soylenecegine karar verir ([Cue]);
 * NASIL soylenecegi burasi. Ayni ayrim TFLite'ta da var.
 *
 * MOTOR SECIMI — SISTEM VARSAYILANI YETERLI DEGIL:
 * Ilk surum sistemin varsayilan TTS motorunu kullaniyordu ve Turkce cihazda
 * INGILIZCE konusuyordu. Sebep:
 *
 *   SamsungTTS: [isAvailable] tur-TUR-null is LANG_NOT_SUPPORTED
 *
 * Cihazin dili `tr-TR`'ydi, varsayilan motor Samsung TTS'ti ve Samsung TTS o
 * cihazda Turkce desteklemiyordu. Ayni cihazda Google TTS **Turkce paketiyle
 * birlikte** zaten kuruluydu — yani ses vardi, yanlis motora soruluyordu.
 *
 * Bu yuzden motor artik SABIT DEGIL, SECILIYOR: once sistem varsayilani denenir,
 * hedef dili desteklemiyorsa kurulu diger motorlar sirayla denenir (Google
 * oncelikli). Hicbiri desteklemiyorsa Ingilizce'ye dusulur — sessiz kalmaktansa
 * anlasilir bir dilde konusmak iyidir.
 *
 * Kullaniciyi "Ayarlar > Erisilebilirlik > Metin okuma" yoluna sokmuyoruz;
 * cozulebilir bir sorun icin kullaniciyi ayar menusune gondermek, ozelligin
 * kullanilmamasi demektir.
 *
 * KUYRUK DAVRANISI — `QUEUE_FLUSH`:
 * Yeni bir cue geldiginde onceki KESILIYOR. Bir tekrar ~2 saniye, konusma ~1.5
 * saniye. Kuyruga eklersek uyarilar birikir ve kullanici uc tekrar onceki hatayi
 * duyar — o hata artik gecmiste kaldi. Gec gelen dogru bilgi, zamaninda gelen
 * kaba bilgiden kotudur.
 *
 * SES ODAGI (AUDIO FOCUS):
 * Ilk `speak()` cagrisinda TRANSIENT_MAY_DUCK odagi bir kez istenir ve
 * [close]'a kadar tutulur — UTTERANCE BASINA degil. Sebep: `QUEUE_FLUSH`
 * yuzunden bir onceki sesin `onDone`/`onError` geri cagrisi YENI sesin
 * baslamasindan SONRA gelebilir; odagi utterance basina birak/al yapmak bu
 * yarisi durumunda odagi yanlislikla erken birakabilirdi. Oturum boyunca
 * tutmak basit ve dogru: zaten muzigi TAMAMEN kesmiyor, sadece kisiyor
 * (`USAGE_ASSISTANCE_NAVIGATION_GUIDANCE`), bir antrenman oturumu boyunca
 * kisik kalmasi kabul edilebilir bir bedel.
 *
 * THREAD: [speak] analiz thread'inden cagriliyor; `TextToSpeech.speak` asenkron
 * ve kendi icinde thread-safe. Kurulum geri cagrilari ana thread'e gelir, o
 * yuzden [ready] ve [engine] `@Volatile`.
 */
class VoiceCoach(
    private val context: Context,
    /**
     * Egzersizin kurulum kapisi — "pozisyona gec" talimatinin hangi hareketi
     * anlatacagini belirler.
     *
     * SESLI TALIMAT EKRANDAKINDEN DAHA ONEMLI: mekik yaparken kullanici sirt ustu
     * yatiyor ve telefonu goremiyor. Yanlis talimat ("sinav pozisyonuna gec")
     * duyulan TEK talimat olurdu.
     */
    private val inPositionFeature: PositionFeature = PositionFeature.TORSO_INCLINATION,
    /**
     * Hangi egzersiz — bazi uyarilarin CUMLESI egzersize gore degisiyor.
     *
     * `TOO_FAST` iki egzersizde de ayni hata ama farkli hareket: sinavda
     * "daha kontrollu IN", mekikte "daha kontrollu KALK". Sesli kanal mekikte
     * TEK kanal (kullanici sirt ustu, ekrani goremiyor); yanlis yon soylemek
     * duyulan tek talimati yanlis yapardi.
     *
     * ★ NEDEN [inPositionFeature]'DAN TURETILMEDI ★
     * O alan kurulum kapisini soyluyor ve iki egzersiz ayni kapiyi paylasabilir
     * (squat da `KNEE_ANGLE` kullanacak). Egzersiz kimligini kurulum kapisindan
     * cikarmak, ucuncu egzersizde sessizce yanlis cumleye yol acardi.
     */
    private val exerciseId: String = WorkoutRecord.PUSH_UP,
) : Closeable {

    @Volatile
    private var engine: TextToSpeech? = null

    @Volatile
    private var ready = false

    /** Kullanici sesi kapatabilir. Kapaliyken hicbir sey soylenmez. */
    @Volatile
    var enabled: Boolean = true

    /**
     * Konusma hizi carpani. 1.0 motorun kendi normali.
     *
     * NEDEN VARSAYILAN 1.0 DEGIL:
     * TTS motorlarinin varsayilan hizi OKUMA icin ayarlanmis — bir paragrafi
     * rahat takip etmeye gore. Burada durum farkli: kullanici hareket halinde ve
     * bir tekrar ~2 saniye. O pencerede yetismeyen bir uyari, bir sonraki tekrarin
     * ustune biner ve ikisi de anlasilmaz.
     */
    @Volatile
    var speechRate: Float = VoiceSettingsStore.DEFAULT_RATE
        set(value) {
            field = value.coerceIn(MIN_RATE, MAX_RATE)
        }

    /** Denenecek motorlar; ilk basarisiz denemede dolduruluyor. */
    private var candidates: MutableList<String>? = null

    private val targetLocale: Locale =
        if (Locale.getDefault().language == "tr") Locale("tr", "TR") else Locale.ENGLISH

    private val settings = VoiceSettingsStore(context)

    private val character: CoachCharacter = settings.character

    private val audioManager: AudioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private var audioFocusRequest: AudioFocusRequest? = null
    private var focusHeld = false

    init {
        speechRate = settings.speechRate
        start(enginePackage = null)   // null = sistem varsayilani
    }

    /**
     * Hizi bir sonraki kademeye gecirir ve kaydeder.
     *
     * Serbest kaydirici yerine kademe: kullanici antrenman sirasinda ince ayar
     * yapmak istemiyor, "biraz daha hizli" demek istiyor.
     */
    fun cycleSpeechRate(): Float {
        val next = RATE_STEPS.firstOrNull { it > speechRate + 0.01f } ?: RATE_STEPS.first()
        speechRate = next
        settings.speechRate = next
        engine?.setSpeechRate(effectiveRate())
        return next
    }

    /**
     * Bu cihazda hedef dil icin secilebilir sesler.
     *
     * Ag baglantisi gerektiren sesler ELENIYOR: antrenman sirasinda internet
     * kesilebilir ve o an sessiz kalmak, yanlis sesten iyidir.
     */
    fun availableVoices(): List<VoiceOption> {
        val tts = engine ?: return emptyList()
        return runCatching {
            tts.voices
                ?.filter { voice ->
                    voice.locale?.language == targetLocale.language && !voice.isNetworkConnectionRequired
                }
                ?.sortedBy { it.name }
                ?.map { voice -> VoiceOption(voice.name, voiceLabel(voice.name, voice.locale?.displayCountry)) }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    override fun close() {
        ready = false
        abandonAudioFocus()
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    // -----------------------------------------------------------------------

    private fun start(enginePackage: String?) {
        engine = TextToSpeech(
            context,
            { status -> onInit(status, enginePackage) },
            enginePackage,
        )
    }

    private fun onInit(status: Int, enginePackage: String?) {
        val tts = engine ?: return
        val label = enginePackage ?: "sistem varsayilani"

        if (status != TextToSpeech.SUCCESS) {
            Log.w(TAG, "$label baslatilamadi ($status)")
            tryNext(tts)
            return
        }

        if (supportsTarget(tts)) {
            tts.language = targetLocale
            configure(tts)
            ready = true
            Log.i(TAG, "TTS hazir: $label / $targetLocale")
            return
        }

        Log.w(TAG, "$label $targetLocale desteklemiyor")

        // Alternatif motor listesi ancak basarili bir baglantidan sonra okunabilir.
        if (candidates == null) {
            candidates = tts.engines
                .map { it.name }
                .filter { it != enginePackage && it != tts.defaultEngine }
                // Google TTS cok dilli; once o denenir.
                .sortedBy { if (it == GOOGLE_TTS) 0 else 1 }
                .toMutableList()
            Log.i(TAG, "denenecek motorlar: ${candidates}")
        }

        tryNext(tts)
    }

    private fun tryNext(current: TextToSpeech) {
        val next = candidates?.removeFirstOrNull()

        if (next == null) {
            // Hicbir motor hedef dili desteklemiyor: Ingilizce ile devam.
            // Sessizlik, yanlis telaffuzdan da kotudur.
            Log.w(TAG, "hicbir motor $targetLocale desteklemiyor, Ingilizce'ye dusuluyor")
            current.language = Locale.ENGLISH
            configure(current)
            ready = true
            return
        }

        // Basarisiz motoru birak: acik kalirsa servis baglantisi sizar.
        current.shutdown()
        start(next)
    }

    private fun supportsTarget(tts: TextToSpeech): Boolean =
        runCatching { tts.isLanguageAvailable(targetLocale) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE

    /** Kullanicinin sectigi hiz VE karakterin pitch/hiz sapmasi birlikte. */
    private fun effectiveRate(boosted: Boolean = false): Float {
        val base = speechRate * character.rateMultiplier
        val withBoost = if (boosted) base * COUNT_RATE_BOOST else base
        return withBoost.coerceIn(MIN_RATE, MAX_RATE)
    }

    private fun configure(tts: TextToSpeech) {
        tts.setSpeechRate(effectiveRate())
        tts.setPitch(character.pitch)
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                // Muzik calarken sesi tamamen kesmez, uzerine biner.
                // Antrenman yaparken muzik dinlemek yaygin.
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )

        // Kullanicinin sectigi sistem sesi varsa VE hala mevcutsa uygula.
        // Mevcut degilse (kaldirildi/guncellendi) SESSIZCE motorun varsayilanina
        // dusulur — cokmek ya da hata gostermek yerine.
        settings.selectedVoiceName?.let { name ->
            val match = runCatching { tts.voices?.firstOrNull { it.name == name } }.getOrNull()
            if (match != null) tts.voice = match
        }
    }

    fun speak(cue: Cue) {
        if (!enabled || !ready) return
        requestAudioFocus()

        // Sayi duyurusu sadece rakam: TTS motoru rakami dilin kendi sayi
        // sistemine gore telaffuz ediyor, ayri bir cevirim gerekmiyor.
        val text = when (cue) {
            is Cue.RepCount -> cue.count.toString()
            // Set numarasi cumlenin icine giriyor ("3. sete hazir misin"), bu
            // yuzden bicimlendirme gerekiyor.
            is Cue.RestOver -> context.getString(restOverRes(), cue.nextSetIndex)
            is Cue.SetEnd -> context.getString(setEndRes(), cue.repCount, cue.cleanRepCount)
            is Cue.RestCountdown -> cue.secondsRemaining.toString()
            is Cue.Motivation -> context.getString(motivationRes(), cue.milestoneReps)
            else -> context.getString(messageFor(cue))
        }

        // Sayilar mesajlardan HIZLI okunuyor. "uc" tek heceli ve beklenen bir
        // sey — hizli soylense de anlasilir. Form uyarisi ise yeni bilgi tasiyor
        // ve dogru anlasilmasi gerekiyor; onu ayni hizda okumak riskli olurdu.
        val boosted = cue is Cue.RepCount || cue is Cue.RestCountdown
        engine?.setSpeechRate(effectiveRate(boosted))

        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, cue.utteranceId())
    }

    private fun requestAudioFocus() {
        if (focusHeld) return
        val manager = audioManager
        val request = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .build()
            .also { audioFocusRequest = it }

        val result = runCatching { manager.requestAudioFocus(request) }.getOrNull()
        focusHeld = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        val request = audioFocusRequest ?: return
        runCatching { audioManager.abandonAudioFocusRequest(request) }
        focusHeld = false
    }

    // -----------------------------------------------------------------------

    private fun Cue.utteranceId(): String = when (this) {
        is Cue.Form -> "form_${error.name}_${severity.name}"
        is Cue.RepCount -> "rep_$count"
        is Cue.Setup -> "setup_${check.name}"
        is Cue.RestOver -> "rest_over_$nextSetIndex"
        is Cue.SetEnd -> "set_end_${repCount}_$cleanRepCount"
        is Cue.RestCountdown -> "countdown_$secondsRemaining"
        is Cue.Tempo -> "tempo_${phase.name}"
        is Cue.Motivation -> "motivation_$milestoneReps"
    }

    private fun restOverRes(): Int = when (character) {
        CoachCharacter.STERN -> R.string.rest_over_stern
        CoachCharacter.NORMAL -> R.string.rest_over
        CoachCharacter.CALM -> R.string.rest_over_calm
    }

    private fun setEndRes(): Int = when (character) {
        CoachCharacter.STERN -> R.string.voice_set_end_stern
        CoachCharacter.NORMAL -> R.string.voice_set_end_normal
        CoachCharacter.CALM -> R.string.voice_set_end_calm
    }

    private fun motivationRes(): Int = when (character) {
        CoachCharacter.STERN -> R.string.voice_motivation_stern
        CoachCharacter.NORMAL -> R.string.voice_motivation_normal
        CoachCharacter.CALM -> R.string.voice_motivation_calm
    }

    private fun messageFor(cue: Cue): Int = when (cue) {
        is Cue.Form -> formRes(cue.error, cue.severity)

        // Ulasilmaz: speak() bunlari dogrudan bicimlendiriyor.
        is Cue.RepCount, is Cue.RestOver, is Cue.SetEnd, is Cue.RestCountdown, is Cue.Motivation ->
            R.string.setup_ready

        is Cue.Tempo -> when (cue.phase) {
            RepState.DESCENDING -> when (character) {
                CoachCharacter.STERN -> R.string.voice_tempo_descend_stern
                CoachCharacter.NORMAL -> R.string.voice_tempo_descend_normal
                CoachCharacter.CALM -> R.string.voice_tempo_descend_calm
            }
            RepState.ASCENDING -> when (character) {
                CoachCharacter.STERN -> R.string.voice_tempo_ascend_stern
                CoachCharacter.NORMAL -> R.string.voice_tempo_ascend_normal
                CoachCharacter.CALM -> R.string.voice_tempo_ascend_calm
            }
            // FeedbackEngine yalnizca DESCENDING/ASCENDING icin Tempo uretiyor
            // (bkz. Cue.Tempo dokumantasyonu); TOP/BOTTOM buraya hic gelmez.
            RepState.TOP, RepState.BOTTOM -> R.string.setup_ready
        }

        is Cue.Setup -> when (cue.check) {
            SetupCheck.FULL_BODY_VISIBLE -> R.string.setup_full_body_visible
            SetupCheck.ADEQUATE_LIGHT -> R.string.setup_adequate_light
            // Sesli uyarida yakin/uzak ayrimi YAPILMIYOR: ayrim torso uzunlugu
            // olcumune dayaniyor ve o bilgi Cue'da yok. Ekranda ayrim var
            // (SetupBanner); seste tek ve guvenli mesaj veriliyor.
            SetupCheck.CORRECT_DISTANCE -> R.string.setup_too_close
            SetupCheck.CORRECT_ANGLE -> R.string.setup_correct_angle
            // Kapiya DEGIL egzersiz kimligine bagli: squat da push-up gibi
            // TORSO_INCLINATION kullaniyor ama talimati farkli. Gerekcenin
            // uzunu SetupBanner'da.
            SetupCheck.IN_POSITION -> when (exerciseId) {
                WorkoutRecord.SIT_UP -> R.string.setup_in_position_situp
                WorkoutRecord.SQUAT -> R.string.setup_in_position_squat
                WorkoutRecord.LUNGE -> R.string.setup_in_position_lunge
                WorkoutRecord.GLUTE_BRIDGE -> R.string.setup_in_position_glute_bridge
                else -> R.string.setup_in_position
            }
            SetupCheck.CAMERA_STABLE -> R.string.setup_camera_stable
        }
    }

    /**
     * Form duzeltmesi — SEVERE ise "cok daha..." varyanti, aksi halde mevcut
     * cumle. Karakterden BAGIMSIZ (bkz. strings.xml'deki SEVERE blogu notu):
     * bu bilgi guvenlik tasiyabilir, kisilige gore yumusatilmaz.
     */
    private fun formRes(error: FormError, severity: CorrectionSeverity): Int {
        val mild = when (error) {
            FormError.HIP_SAG -> R.string.form_hip_sag
            FormError.HIP_PIKE -> R.string.form_hip_pike
            FormError.INSUFFICIENT_DEPTH -> R.string.form_insufficient_depth
            FormError.PARTIAL_LOCKOUT -> R.string.form_partial_lockout

            // Tek egzersize gore degisen cumle — gerekcesi [exerciseId]'de.
            FormError.TOO_FAST -> if (exerciseId == WorkoutRecord.SIT_UP) {
                R.string.form_too_fast_situp
            } else {
                R.string.form_too_fast
            }

            FormError.INSUFFICIENT_FLEXION -> R.string.form_insufficient_flexion
            FormError.INCOMPLETE_RETURN -> R.string.form_incomplete_return
            FormError.FEET_LIFT -> R.string.form_feet_lift
            FormError.EXCESSIVE_FORWARD_LEAN -> R.string.form_forward_lean
            FormError.HEEL_LIFT -> R.string.form_heel_lift
            FormError.INCOMPLETE_EXTENSION -> R.string.form_incomplete_extension
            FormError.NECK_PULL -> R.string.form_neck_pull
        }
        if (severity != CorrectionSeverity.SEVERE) return mild

        return when (error) {
            FormError.HIP_SAG -> R.string.form_hip_sag_severe
            FormError.HIP_PIKE -> R.string.form_hip_pike_severe
            FormError.INSUFFICIENT_DEPTH -> R.string.form_insufficient_depth_severe
            FormError.PARTIAL_LOCKOUT -> R.string.form_partial_lockout_severe
            FormError.TOO_FAST -> if (exerciseId == WorkoutRecord.SIT_UP) {
                R.string.form_too_fast_situp_severe
            } else {
                R.string.form_too_fast_severe
            }
            FormError.INSUFFICIENT_FLEXION -> R.string.form_insufficient_flexion_severe
            FormError.INCOMPLETE_RETURN -> R.string.form_incomplete_return_severe
            FormError.FEET_LIFT -> R.string.form_feet_lift_severe
            FormError.EXCESSIVE_FORWARD_LEAN -> R.string.form_forward_lean_severe
            FormError.HEEL_LIFT -> R.string.form_heel_lift_severe
            FormError.INCOMPLETE_EXTENSION -> R.string.form_incomplete_extension_severe
            FormError.NECK_PULL -> R.string.form_neck_pull_severe
        }
    }
}
