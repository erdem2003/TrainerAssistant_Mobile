package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.HealthApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SleepSetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WaterAddRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WaterSetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gunluk saglik kaydi (ADR 0010) — su takibi.
 *
 * Uyku ve kilo gecmisi ayni desende eklenecek; su an sunucuda yalnizca
 * `water_logs` tablosu var (bkz. health-service 001_initial.sql).
 */
@Singleton
class HealthRepository @Inject constructor(
    private val api: HealthApi,
    private val gson: Gson,
) {
    suspend fun water(date: LocalDate): ApiResult<Int> =
        when (val result = safeApiCall(gson) { api.water(date.toString()) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.amountMl)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /** Gunun toplamina EKLER. Idempotent DEGIL — birikimli islem. */
    suspend fun addWater(date: LocalDate, amountMl: Int): ApiResult<Int> =
        when (
            val result = safeApiCall(gson) {
                api.addWater(date.toString(), WaterAddRequest(amountMl))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.amountMl)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /** Gunun toplamini DOGRUDAN ayarlar. Yanlis eklemeyi duzeltmenin yolu. */
    suspend fun setWater(date: LocalDate, amountMl: Int): ApiResult<Int> =
        when (
            val result = safeApiCall(gson) {
                api.setWater(date.toString(), WaterSetRequest(amountMl))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.amountMl)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun waterRange(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Map<LocalDate, Int>> =
        when (
            val result = safeApiCall(gson) {
                api.waterRange(from.toString(), to.toString())
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                result.data.days.mapNotNull { dto ->
                    try {
                        LocalDate.parse(dto.date) to dto.amountMl
                    } catch (_: DateTimeParseException) {
                        null
                    }
                }.toMap(),
            )

            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    // --- Uyku ---------------------------------------------------------------

    /** `null` = kayit yok ("girmedim"), 0 = "hic uyumadim". */
    suspend fun sleep(date: LocalDate): ApiResult<Int?> =
        when (val result = safeApiCall(gson) { api.sleep(date.toString()) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.minutes)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun setSleep(date: LocalDate, minutes: Int): ApiResult<Int?> =
        when (
            val result = safeApiCall(gson) {
                api.setSleep(date.toString(), SleepSetRequest(minutes))
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.minutes)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun deleteSleep(date: LocalDate): ApiResult<Unit> =
        safeApiCall(gson) { api.deleteSleep(date.toString()) }

    /**
     * Aralikta KAYDI OLAN geceler. Kaydi olmayan gun haritada YOKTUR.
     *
     * Sifirla doldurmak, ortalamayi asagi cekerdi: kullanicinin girmedigi bir
     * gece "0 saat uyudu" sayilamaz.
     */
    suspend fun sleepRange(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<Map<LocalDate, Int>> =
        when (
            val result = safeApiCall(gson) {
                api.sleepRange(from.toString(), to.toString())
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                result.data.days.mapNotNull { dto ->
                    val minutes = dto.minutes ?: return@mapNotNull null
                    try {
                        LocalDate.parse(dto.date) to minutes
                    } catch (_: DateTimeParseException) {
                        null
                    }
                }.toMap(),
            )

            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
}
