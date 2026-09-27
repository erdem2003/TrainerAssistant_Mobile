package com.bitirmeprojesi.trainerasistantmobile.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Ayarlar > Görünüm > Tema. */
enum class ThemeMode(val label: String) { LIGHT("Açık"), DARK("Koyu"), SYSTEM("Sistem") }

/**
 * Tema tercihi — cihazda, SharedPreferences'ta. Uygulama genelinde tek kaynak;
 * [HacimTheme] varsayılan olarak buradan okur.
 *
 * VARSAYILAN AÇIK, "SİSTEM" DEĞİL: ekranların koyu modu Figma'da yalnız Ayarlar
 * için çizildi ve emülatörde yalnız o doğrulandı. Sistem koyu olan kullanıcıya
 * doğrulanmamış bir koyu arayüz dayatmak yerine seçim kullanıcıda.
 */
object Appearance {
    private const val PREFS = "appearance"
    private const val KEY = "theme_mode"
    private val state = MutableStateFlow(ThemeMode.LIGHT)
    val mode: StateFlow<ThemeMode> = state

    fun init(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        state.value = saved?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT
    }

    fun set(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
        state.value = mode
    }
}

@Composable
fun appIsDark(): Boolean {
    val mode by Appearance.mode.collectAsState()
    return when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}
