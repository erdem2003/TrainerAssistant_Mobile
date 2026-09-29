package com.bitirmeprojesi.trainerasistantmobile.data.local

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Oturum anahtarı — Firebase Auth (ADR 0019, `firebase` dalı).
 *
 * Eskiden erişim/yenileme token çiftini DataStore'da tutuyordu. Artık tek kaynak
 * Firebase Auth: oturum Firebase SDK'sında kalıcı, ID token'ı SDK saatlik
 * yeniliyor. Sınıfın dışa dönük yüzü (isLoggedIn, expired, expire, currentAccess)
 * bilerek aynı bırakıldı — gezinme, interceptor ve soket istemcisi değişmedi.
 *
 * "Oturum açık" = e-postası DOĞRULANMIŞ ya da Google ile giren kullanıcı.
 * Doğrulanmamış e-posta hesabı Firebase'de oturum açmış görünür ama uygulama onu
 * kapıda tutar (eski sunucunun EMAIL_NOT_VERIFIED davranışıyla aynı).
 */
@Singleton
class TokenStore @Inject constructor(
    @Suppress("unused") private val context: Context,
) {
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    val isLoggedIn: Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser.isActive()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    /**
     * Son oturum sonu bir SÜRE DOLMASI mıydı (token yenilenemedi), yoksa
     * kullanıcının kendi çıkışı mı? Gezinme ilkinde "Oturum süresi doldu"
     * ekranını, ikincisinde karşılamayı gösteriyor.
     */
    @Volatile
    var expired: Boolean = false
        private set

    /** [clear]'in "oturum süresi doldu" hali — yalnızca `TokenAuthenticator` çağırır. */
    suspend fun expire() {
        expired = true
        clear()
    }

    /** Başarılı giriş sonrası çağrılır; önceki "süre doldu" işaretini siler. */
    fun markSignedIn() {
        expired = false
    }

    suspend fun clear() {
        auth.signOut()
    }

    /** Sunucuya gidecek Firebase ID token'ı (SDK önbelleğinden, gerekiyorsa yeniler). */
    suspend fun currentAccess(forceRefresh: Boolean = false): String? {
        val user = auth.currentUser ?: return null
        if (!user.isActive()) return null
        return runCatching { user.getIdToken(forceRefresh).await().token }.getOrNull()
    }

    /**
     * Servislerin kullanıcı kimliği (UUIDv5) — backend'in Firebase kullanıcısına
     * yazdığı `nabiz_uid` talebi. Talep token yenilenene kadar görünmez; yoksa
     * token bir kez zorla yenilenir. Firestore kuralları ve AdMob SSV bunu kullanır.
     */
    suspend fun nabizUserId(): String? {
        val user = auth.currentUser ?: return null
        val claim = user.getIdToken(false).await().claims["nabiz_uid"] as? String
        return claim ?: user.getIdToken(true).await().claims["nabiz_uid"] as? String
    }
}

/** Doğrulanmış e-posta ya da e-posta/parola dışı sağlayıcı (Google). */
internal fun com.google.firebase.auth.FirebaseUser?.isActive(): Boolean =
    this != null && (isEmailVerified || providerData.any { it.providerId != "password" && it.providerId != "firebase" })
