package com.bitirmeprojesi.trainerasistantmobile.voice

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.util.Log
import com.bitirmeprojesi.trainerasistant.core.feedback.Cue
import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.pose.SetupCheck
import com.bitirmeprojesi.trainerasistantmobile.R
import java.io.Closeable
import java.util.Locale

private const val TAG = "VoiceCoach"

/**
 * [Cue]'yu sese cevirir.
 *
 * NEDEN `:app`'TE:
 * `TextToSpeech` bir Android servisi ve metinler `strings.xml`'den geliyor.
 * `:core` saf JVM kalir ve yalnizca NE soylenecegine karar verir ([Cue]);
 * NASIL soylenecegi burasi. Ayni ayrim TFLite'ta da var.
 *
 * DIL:
 * Cihazin dili TR ise Turkce, degilse Ingilizce. `strings.xml` / `values-en`
 * zaten bu ayrimi yapiyor; TTS motoruna da ayni locale veriliyor ki Turkce
 * metin Ingilizce telaffuzla okunmasin.
 *
 * KUYRUK DAVRANISI — `QUEUE_FLUSH`:
 * Yeni bir cue geldiginde onceki KESILIYOR. Sebep: bir tekrar ~2 saniye ve
 * konusma 1.5 saniye suruyor. Kuyruga eklersek uyarilar birikir ve kullanici
 * uc tekrar onceki hatayi duyar — o hata artik gecmiste kaldi. Gec gelen dogru
 * bilgi, zamaninda gelen kaba bilgiden kotudur.
 *
 * Emniyet uyarilari zaten cooldown'i bypass ediyor (FeedbackEngine); onlarin
 * kesilmemesi degil, HEMEN soylenmesi onemli.
 *
 * THREAD: [speak] analiz thread'inden cagriliyor. `TextToSpeech.speak` kendi
 * icinde thread-safe ve asenkron; blokllamiyor.
 */
class VoiceCoach(private val context: Context) : Closeable {

    @Volatile
    private var engine: TextToSpeech? = null

    @Volatile
    private var ready = false

    /** Kullanici sesi kapatabilir. Kapaliyken hicbir sey soylenmez. */
    @Volatile
    var enabled: Boolean = true

    init {
        engine = TextToSpeech(context) { status ->
            if (status != TextToSpeech.SUCCESS) {
                Log.e(TAG, "TTS baslatilamadi: $status")
                return@TextToSpeech
            }

            val locale = if (Locale.getDefault().language == "tr") {
                Locale("tr", "TR")
            } else {
                Locale.ENGLISH
            }

            val result = engine?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Turkce paketi yuklu degilse Ingilizce'ye dus: sessiz kalmaktansa
                // anlasilir bir dilde konusmak iyidir.
                Log.w(TAG, "$locale desteklenmiyor, Ingilizce'ye dusuluyor")
                engine?.setLanguage(Locale.ENGLISH)
            }

            engine?.setAudioAttributes(
                AudioAttributes.Builder()
                    // ASSISTANT: muzik calarken sesi tamamen kesmez, uzerine biner.
                    // Antrenman yaparken muzik dinlemek yaygin.
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )

            ready = true
            Log.i(TAG, "TTS hazir: $locale")
        }
    }

    fun speak(cue: Cue) {
        if (!enabled || !ready) return

        // Sayi duyurusu sadece rakam: "bir", "iki"... TTS motoru rakami dilin
        // kendi sayi sistemine gore telaffuz ediyor, ayri bir cevirim gerekmiyor.
        val text = if (cue is Cue.RepCount) {
            cue.count.toString()
        } else {
            context.getString(messageFor(cue))
        }

        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, cue.utteranceId())
    }

    override fun close() {
        ready = false
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    private fun Cue.utteranceId(): String = when (this) {
        is Cue.Form -> "form_${error.name}"
        is Cue.RepCount -> "rep_$count"
        is Cue.Setup -> "setup_${check.name}"
    }

    private fun messageFor(cue: Cue): Int = when (cue) {
        is Cue.Form -> when (cue.error) {
            FormError.HIP_SAG -> R.string.form_hip_sag
            FormError.HIP_PIKE -> R.string.form_hip_pike
            FormError.INSUFFICIENT_DEPTH -> R.string.form_insufficient_depth
            FormError.PARTIAL_LOCKOUT -> R.string.form_partial_lockout
            FormError.TOO_FAST -> R.string.form_too_fast
        }

        // Ulasilmaz: speak() sayiyi dogrudan okuyor.
        is Cue.RepCount -> R.string.setup_ready

        is Cue.Setup -> when (cue.check) {
            SetupCheck.FULL_BODY_VISIBLE -> R.string.setup_full_body_visible
            SetupCheck.ADEQUATE_LIGHT -> R.string.setup_adequate_light
            // Sesli uyarida yakin/uzak ayrimi YAPILMIYOR: ayrim torso uzunlugu
            // olcumune dayaniyor ve o bilgi Cue'da yok. Ekranda ayrim var
            // (SetupBanner); seste tek ve guvenli mesaj veriliyor.
            SetupCheck.CORRECT_DISTANCE -> R.string.setup_too_close
            SetupCheck.CORRECT_ANGLE -> R.string.setup_correct_angle
            SetupCheck.IN_POSITION -> R.string.setup_in_position
            SetupCheck.CAMERA_STABLE -> R.string.setup_camera_stable
        }
    }
}
