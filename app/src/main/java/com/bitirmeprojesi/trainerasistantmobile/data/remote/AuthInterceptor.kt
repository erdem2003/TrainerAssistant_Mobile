package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Her istege `Authorization: Bearer <access>` ekler.
 *
 * KIMLIK UCLARI HARIC: giris ve kayit isteklerine token eklemenin anlami yok
 * (henuz yok) ve suresi dolmus bir token gondermek gereksiz 401 uretirdi.
 *
 * `runBlocking` burada guvenli: OkHttp interceptor'lari zaten kendi is
 * havuzunda calisiyor, ana thread bloklanmiyor. Okuma DataStore'dan tek bir
 * deger cekiyor, milisaniyeler suruyor.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStore: TokenStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        if (request.url.encodedPath.isPublicAuthPath()) {
            return chain.proceed(request)
        }

        val token = runBlocking { tokenStore.currentAccess() }
            ?: return chain.proceed(request)

        return chain.proceed(
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        )
    }

    private fun String.isPublicAuthPath(): Boolean =
        contains("/v1/auth/registrations") ||
            contains("/v1/auth/sessions") ||
            contains("/v1/auth/password-resets")
}

/**
 * 401 alinca access token'i BIR KEZ yeniler ve istegi tekrarlar.
 *
 * NEDEN AUTHENTICATOR, NEDEN INTERCEPTOR DEGIL:
 * OkHttp `Authenticator`'i yalnizca 401 aldiginda cagirir ve tekrar sayisini
 * kendisi izler. Interceptor'da yapsaydik her istekte token suresini kontrol
 * etmek ya da sonsuz dongu riskini elle yonetmek gerekirdi.
 *
 * SONSUZ DONGU KORUMASI: `responseCount` ile tek deneme. Yenileme de basarisiz
 * olursa token'lar temizleniyor ve kullanici giris ekranina dusuyor — sunucu
 * tarafinda muhtemelen aile iptal edilmis (yeniden kullanim tespiti).
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStore: TokenStore,
    private val refreshClient: RefreshClient,
) : okhttp3.Authenticator {

    override fun authenticate(route: okhttp3.Route?, response: Response): okhttp3.Request? {
        if (response.responseCount() > 1) return null

        val refresh = runBlocking { tokenStore.currentRefresh() } ?: return null
        val pair = runBlocking { refreshClient.refresh(refresh) }

        if (pair == null) {
            // Yenileme basarisiz: oturum gercekten bitti.
            runBlocking { tokenStore.expire() }
            return null
        }

        runBlocking { tokenStore.save(pair.accessToken, pair.refreshToken) }

        return response.request.newBuilder()
            .header("Authorization", "Bearer ${pair.accessToken}")
            .build()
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
