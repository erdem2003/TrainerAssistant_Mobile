package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RefreshRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.TokenPairDto
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Token yenileme — AYRI BIR ISTEMCI uzerinden.
 *
 * NEDEN AYRI: yenileme cagrisi ana `OkHttpClient`'i kullansaydi, o istemcinin
 * `Authenticator`'i yenileme isteginin kendi 401'ini yakalayip tekrar yenilemeye
 * calisirdi — sonsuz dongu. Yenileme istemcisinde authenticator YOK.
 */
@Singleton
class RefreshClient @Inject constructor(
    // `@Named("refresh")` ZORUNLU: varsayilan istemcide Authenticator var ve
    // yenileme cagrisi onu kullanirsa kendi 401'i yine yenilemeyi tetikler.
    @Named("refresh") private val api: AuthApi,
) {
    suspend fun refresh(refreshToken: String): TokenPairDto? = runCatching {
        val response = api.refresh(RefreshRequest(refreshToken))
        if (response.isSuccessful) response.body() else null
    }.getOrNull()
}
