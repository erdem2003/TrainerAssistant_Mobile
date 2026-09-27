package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Her isteğe `Authorization: Bearer <Firebase ID token>` ekler (ADR 0019).
 *
 * Token Firebase SDK'sının önbelleğinden geliyor; süresi dolmak üzereyse SDK
 * kendisi yeniliyor. `runBlocking` güvenli: OkHttp interceptor'ları kendi iş
 * havuzunda çalışıyor, ana thread bloklanmıyor.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStore: TokenStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = runBlocking { tokenStore.currentAccess() } ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().header("Authorization", "Bearer $token").build())
    }
}

/**
 * 401 alınca Firebase ID token'ını ZORLA yeniler ve isteği BİR KEZ tekrarlar.
 *
 * Yenileme de başarısızsa (hesap silinmiş/devre dışı, oturum iptal) oturum
 * gerçekten bitmiştir: "Oturum süresi doldu" ekranına düşülür.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStore: TokenStore,
) : okhttp3.Authenticator {

    override fun authenticate(route: okhttp3.Route?, response: Response): okhttp3.Request? {
        if (response.responseCount() > 1) return null
        val fresh = runBlocking { tokenStore.currentAccess(forceRefresh = true) }
        if (fresh == null) {
            runBlocking { tokenStore.expire() }
            return null
        }
        return response.request.newBuilder().header("Authorization", "Bearer $fresh").build()
    }

    private fun Response.responseCount(): Int {
        var count = 1
        var prior = priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
