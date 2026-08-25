package com.bitirmeprojesi.trainerasistantmobile.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Ayarlar ekraninin sistem sesi listesi icin — [VoiceCoach] OLMADAN.
 *
 * NEDEN AYRI: Ayarlar ekraninda aktif bir antrenman/kamera oturumu yok, yani
 * kalici bir `VoiceCoach` (dolayisiyla kalici bir TTS motoru) yok. Bu liste
 * icin motoru KISA SURELI kurup, sorup, HEMEN kapatiyoruz — Ayarlar ekrani
 * acikken sesli koclugun tum omru boyunca bir TTS servisine baglı kalmasi
 * gereksiz kaynak tuketimi olurdu.
 */
suspend fun queryAvailableVoices(context: Context): List<VoiceOption> =
    suspendCancellableCoroutine { continuation ->
        var tts: TextToSpeech? = null
        val targetLanguage = if (Locale.getDefault().language == "tr") "tr" else "en"

        tts = TextToSpeech(context) { status ->
            val engine = tts
            val voices = if (status == TextToSpeech.SUCCESS && engine != null) {
                runCatching {
                    engine.voices
                        ?.filter { it.locale?.language == targetLanguage && !it.isNetworkConnectionRequired }
                        ?.sortedBy { it.name }
                        ?.map { VoiceOption(it.name, voiceLabel(it.name, it.locale?.displayCountry)) }
                }.getOrNull().orEmpty()
            } else {
                emptyList()
            }
            if (continuation.isActive) continuation.resume(voices)
            engine?.shutdown()
        }

        continuation.invokeOnCancellation { tts?.shutdown() }
    }

internal fun voiceLabel(name: String, country: String?): String =
    if (!country.isNullOrBlank()) "$name ($country)" else name
