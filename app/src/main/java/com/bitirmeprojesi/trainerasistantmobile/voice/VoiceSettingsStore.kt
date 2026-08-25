package com.bitirmeprojesi.trainerasistantmobile.voice

import android.content.Context
import com.bitirmeprojesi.trainerasistant.core.feedback.FeedbackIntensity

/**
 * Sesli koclugun kullanici tercihleri — hiz, karakter, yogunluk, sistem sesi.
 *
 * NEDEN SharedPreferences, DATASTORE DEGIL:
 * Projenin geri kalani (`TokenStore`, `ReminderStore`) DataStore kullaniyor ve bu
 * bilincli bir tutarsizlik — [VoiceCoach] `remember { VoiceCoach(context, ...) }`
 * ile Compose disinda, SENKRON olarak kuruluyor (`init` blogunda hizi hemen
 * okuyup TTS motoruna veriyor). DataStore'un okumasi Flow/suspend, yani asenkron;
 * buraya tasimak `VoiceCoach`'un kurulumunu da asenkronlastirmayi (once varsayilan
 * degerle baslat, DataStore emit edince guncelle) gerektirirdi. Iki kucuk anahtar
 * (hiz + karakter) icin bu karmasikligi almak bu turun kapsami disinda birakildi —
 * SharedPreferences burada dogru arac, DataStore her yerde "daha tutarli" olsun
 * diye zorlanmadi.
 *
 * NEDEN AYRI SINIF, VoiceCoach'UN ICINDE DEGIL:
 * Ayarlar ekrani bu tercihleri VoiceCoach OLMADAN (kamera acik degilken)
 * okuyup yazabilmeli. Ayrica [FeedbackEngine] (`:core`) kurulurken de
 * [intensity] okunuyor — VoiceCoach'a bagimli olmamali.
 *
 * KAPSAM: degisiklikler bir SONRAKI oturumda uygulanir, aktif bir antrenmanin
 * ortasinda canli degismez. `VoiceCoach`/`FeedbackEngine` her ikisi de
 * `CameraPreview` acilirken bir kez kuruluyor (bkz. `remember(profile) {...}`),
 * ayarlar oradan okunuyor.
 */
class VoiceSettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var speechRate: Float
        get() = prefs.getFloat(KEY_RATE, DEFAULT_RATE)
        set(value) { prefs.edit().putFloat(KEY_RATE, value).apply() }

    var character: CoachCharacter
        get() = prefs.getString(KEY_CHARACTER, null)
            ?.let { name -> CoachCharacter.entries.firstOrNull { it.name == name } }
            ?: CoachCharacter.NORMAL
        set(value) { prefs.edit().putString(KEY_CHARACTER, value.name).apply() }

    var intensity: FeedbackIntensity
        get() = prefs.getString(KEY_INTENSITY, null)
            ?.let { name -> FeedbackIntensity.entries.firstOrNull { it.name == name } }
            ?: FeedbackIntensity.NORMAL
        set(value) { prefs.edit().putString(KEY_INTENSITY, value.name).apply() }

    /** TTS motorunun `Voice.getName()` degeri. `null` = motorun kendi varsayilani. */
    var selectedVoiceName: String?
        get() = prefs.getString(KEY_VOICE, null)
        set(value) { prefs.edit().putString(KEY_VOICE, value).apply() }

    companion object {
        const val DEFAULT_RATE = 1.25f
        private const val PREFS = "voice"
        private const val KEY_RATE = "speech_rate"
        private const val KEY_CHARACTER = "coach_character"
        private const val KEY_INTENSITY = "feedback_intensity"
        private const val KEY_VOICE = "system_voice_name"
    }
}

/**
 * Koc karakteri — pitch, hiz carpani ve (bazi cumlelerde) kelime secimi.
 *
 * NEDEN SADECE UC KARAKTER: Android TTS'te "erkek/kadin sesi" cihaza bagli
 * garanti degil (bazi telefonlarda hedef dil icin tek ses paketi var). `pitch`
 * ise HER cihazda calisir — karakter farki buradan garanti ediliyor, sistem
 * sesi secimi (varsa) EK bir kisisellestirme, tek kaynak degil.
 */
enum class CoachCharacter(val pitch: Float, val rateMultiplier: Float) {
    /** Kalin ton, hizli, emir kipi kisa cumleler. */
    STERN(pitch = 0.85f, rateMultiplier = 1.12f),

    /** Mevcut varsayilan davranis — degisiklik yok. */
    NORMAL(pitch = 1.0f, rateMultiplier = 1.0f),

    /** Ince ton, yavas, tesvik edici. */
    CALM(pitch = 1.15f, rateMultiplier = 0.88f),
}
