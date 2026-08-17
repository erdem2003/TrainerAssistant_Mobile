package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ApiErrorEnvelope
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException

/**
 * Ag cagrisinin sonucu.
 *
 * NEDEN EXCEPTION DEGIL:
 * ADR 0009 ile backend KRITIK YOLDA: her ag hatasi kullaniciya gosterilecek bir
 * duruma donusuyor. Exception firlatmak, her cagriyi try/catch ile sarmalamayi
 * ve hata durumunu ViewModel'e tasimayi zorlastirirdi. Sonucu bir tip olarak
 * tasimak, "bu cagri basarisiz olabilir" bilgisini imzada gorunur kiliyor.
 */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    /**
     * Sunucu sozlesmeye uygun bir hata dondu.
     *
     * @param code MAKINE ICIN sabit kod (`INVALID_CREDENTIALS`, `CODE_INVALID`...).
     *   Istemci buna gore dallanir; [message]'a gore ASLA karar vermez.
     */
    data class Failure(
        val code: String,
        val message: String,
        val httpStatus: Int,
        val correlationId: String? = null,
    ) : ApiResult<Nothing>

    /** Ag yok, sunucuya ulasilamiyor, zaman asimi. */
    data class NetworkError(val cause: Throwable) : ApiResult<Nothing>
}

/** Sunucunun donmedigi, istemcinin uydurdugu kodlar. */
object ClientErrorCodes {
    const val NETWORK = "NETWORK_ERROR"
    const val UNKNOWN = "UNKNOWN_ERROR"
    const val EMPTY_BODY = "EMPTY_BODY"
}

/**
 * Retrofit yanitini [ApiResult]'a cevirir.
 *
 * Hata govdesi `service-contract` §3 bicimindedir; ayristirilamazsa (proxy
 * hatasi, HTML sayfa, bos govde) kod alani `UNKNOWN_ERROR` olur — sessizce
 * basarili saymak yerine acikca bilinmeyen hata denir.
 */
inline fun <T> safeApiCall(gson: Gson, call: () -> Response<T>): ApiResult<T> = try {
    val response = call()
    if (response.isSuccessful) {
        val body = response.body()
        @Suppress("UNCHECKED_CAST")
        when {
            body != null -> ApiResult.Success(body)
            // 204 No Content: govde yok ama basarili. `Unit` bekleyen cagrilar icin.
            response.code() == 204 -> ApiResult.Success(Unit as T)
            else -> ApiResult.Failure(ClientErrorCodes.EMPTY_BODY, "Sunucu bos yanit dondu", response.code())
        }
    } else {
        val raw = response.errorBody()?.string()
        val parsed = raw?.let {
            runCatching { gson.fromJson(it, ApiErrorEnvelope::class.java) }.getOrNull()
        }?.error
        ApiResult.Failure(
            code = parsed?.code ?: ClientErrorCodes.UNKNOWN,
            message = parsed?.message ?: "Beklenmeyen bir hata olustu",
            httpStatus = response.code(),
            correlationId = parsed?.correlationId,
        )
    }
} catch (e: IOException) {
    ApiResult.NetworkError(e)
} catch (e: Exception) {
    ApiResult.Failure(ClientErrorCodes.UNKNOWN, e.message ?: "Beklenmeyen hata", 0)
}
