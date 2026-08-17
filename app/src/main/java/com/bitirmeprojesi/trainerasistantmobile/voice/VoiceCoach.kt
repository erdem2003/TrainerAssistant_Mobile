package com.bitirmeprojesi.trainerasistantmobile.voice

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.feedback.Cue
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.PositionFeature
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
private const val DEFAULT_RATE = 1.25f

/** Sayilar mesajlardan bu kadar hizli okunur. */
private const val COUNT_RATE_BOOST = 1.15f

/** Kullanicinin sectigi hiz kalici olmali; Room ADIM 19'da geliyor, bu ise ayar. */
private const val PREFS = "voice"
private const val KEY_RATE = "speech_rate"

/** Secilebilir hizlar. */
private val RATE_STEPS = listOf(1.0f, 1.25f, 1.5f, 1.75f)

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
    var speechRate: Float = DEFAULT_RATE
        set(value) {
            field = value.coerceIn(MIN_RATE, MAX_RATE)
        }

    /** Denenecek motorlar; ilk basarisiz denemede dolduruluyor. */
    private var candidates: MutableList<String>? = null

    private val targetLocale: Locale =
        if (Locale.getDefault().language == "tr") Locale("tr", "TR") else Locale.ENGLISH

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    init {
        speechRate = prefs.getFloat(KEY_RATE, DEFAULT_RATE)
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
        prefs.edit().putFloat(KEY_RATE, next).apply()
        engine?.setSpeechRate(next)
        return next
    }

    fun speak(cue: Cue) {
        if (!enabled || !ready) return

        // Sayi duyurusu sadece rakam: TTS motoru rakami dilin kendi sayi
        // sistemine gore telaffuz ediyor, ayri bir cevirim gerekmiyor.
        val text = when (cue) {
            is Cue.RepCount -> cue.count.toString()
            // Set numarasi cumlenin icine giriyor ("3. sete hazir misin"), bu
            // yuzden bicimlendirme gerekiyor.
            is Cue.RestOver -> context.getString(R.string.rest_over, cue.nextSetIndex)
            else -> context.getString(messageFor(cue))
        }

        // Sayilar mesajlardan HIZLI okunuyor. "uc" tek heceli ve beklenen bir
        // sey — hizli soylense de anlasilir. Form uyarisi ise yeni bilgi tasiyor
        // ve dogru anlasilmasi gerekiyor; onu ayni hizda okumak riskli olurdu.
        val rate = if (cue is Cue.RepCount) speechRate * COUNT_RATE_BOOST else speechRate
        engine?.setSpeechRate(rate)

        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, cue.utteranceId())
    }

    override fun close() {
        ready = false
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

    private fun configure(tts: TextToSpeech) {
        tts.setSpeechRate(speechRate)
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                // Muzik calarken sesi tamamen kesmez, uzerine biner.
                // Antrenman yaparken muzik dinlemek yaygin.
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
    }

    private fun Cue.utteranceId(): String = when (this) {
        is Cue.Form -> "form_${error.name}"
        is Cue.RepCount -> "rep_$count"
        is Cue.Setup -> "setup_${check.name}"
        is Cue.RestOver -> "rest_over_$nextSetIndex"
    }

    private fun messageFor(cue: Cue): Int = when (cue) {
        is Cue.Form -> when (cue.error) {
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
        }

        // Ulasilmaz: speak() ikisini de dogrudan bicimlendiriyor.
        is Cue.RepCount -> R.string.setup_ready
        is Cue.RestOver -> R.string.setup_ready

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
                else -> R.string.setup_in_position
            }
            SetupCheck.CAMERA_STABLE -> R.string.setup_camera_stable
        }
    }
}
