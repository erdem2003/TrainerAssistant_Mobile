package com.bitirmeprojesi.trainerasistantmobile.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tokenDataStore by preferencesDataStore(name = "auth_tokens")

/**
 * Token saklama.
 *
 * NEDEN DataStore, NEDEN VERITABANI DEGIL:
 * ADR 0009 yerel veritabanini kaldirdi. Ama token bir KULLANICI VERISI DEGIL,
 * bir OTURUM ANAHTARI — sunucuya senkronize edilmez, gecmisi tutulmaz, cihaza
 * ozeldir. Bu yuzden kaldirilan Room katmaniyla ayni sinifta degil.
 *
 * NOT — SIFRELEME:
 * DataStore diski sifrelemez. Android'in uygulama-basi sandbox'i baska
 * uygulamalarin okumasini engelliyor, ama root'lanmis bir cihazda token okunabilir.
 * Uretim icin `EncryptedSharedPreferences` ya da Keystore ile sarmalamak gerekir;
 * bu bilinen ve kabul edilmis bir eksik. Access token zaten 15 dakikalik.
 */
@Singleton
class TokenStore @Inject constructor(
    private val context: Context,
) {
    private val accessKey = stringPreferencesKey("access_token")
    private val refreshKey = stringPreferencesKey("refresh_token")

    val accessToken: Flow<String?> =
        context.tokenDataStore.data.map { it[accessKey] }

    /** Oturum var mi? Uygulama acilisinda hangi ekranin gosterilecegini belirler. */
    val isLoggedIn: Flow<Boolean> =
        context.tokenDataStore.data.map { it[refreshKey] != null }

    /**
     * Son temizlik bir oturum SURESI DOLMASI miydi (yenileme reddedildi), yoksa
     * kullanicinin kendi cikisi mi? Gezinme ilkinde "Oturum suresi doldu"
     * ekranini, ikincisinde karsilamayi gosteriyor. Bellekte tutuluyor: surec
     * olurse zaten acilista karsilamaya dusuluyor.
     */
    @Volatile
    var expired: Boolean = false
        private set

    /** [clear]'in "oturum suresi doldu" hali — yalnizca `TokenAuthenticator` cagirir. */
    suspend fun expire() {
        expired = true
        clear()
    }

    suspend fun save(access: String, refresh: String) {
        expired = false
        context.tokenDataStore.edit {
            it[accessKey] = access
            it[refreshKey] = refresh
        }
    }

    suspend fun clear() {
        context.tokenDataStore.edit { it.clear() }
    }

    /**
     * Interceptor'dan senkron okuma.
     *
     * `runBlocking` yerine `first()` bir suspend cagrisi; interceptor icinde
     * `runBlocking` ile sarmalaniyor. OkHttp interceptor'lari zaten kendi
     * thread havuzunda calisiyor, ana thread bloklanmiyor.
     */
    suspend fun currentAccess(): String? = context.tokenDataStore.data.first()[accessKey]

    suspend fun currentRefresh(): String? = context.tokenDataStore.data.first()[refreshKey]
}
