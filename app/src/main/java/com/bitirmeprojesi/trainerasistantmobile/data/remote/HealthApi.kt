package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SleepDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SleepRangeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SleepSetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WaterAddRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WaterDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WaterRangeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WaterSetRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

/**
 * `health-service` uclari — gunluk saglik kaydi (ADR 0010).
 *
 * `add` ILE `set` AYRI UCLAR: "200 ml daha ictim" ile "toplami 800 yap" farkli
 * niyetler. Tek uc olsaydi istemcinin bir bayrak gondermesi gerekirdi ve
 * bayragi yanlis gondermek sessizce yanlis sayi uretirdi.
 *
 * `add` IDEMPOTENT DEGIL ve olamaz — birikimli bir islem. Ag hatasinda tekrar
 * denemek fazla sayabilir; duzeltme yolu `set`.
 */
interface HealthApi {

    @GET("v1/water")
    suspend fun water(@Query("date") date: String): Response<WaterDayDto>

    @POST("v1/water")
    suspend fun addWater(
        @Query("date") date: String,
        @Body body: WaterAddRequest,
    ): Response<WaterDayDto>

    @PUT("v1/water")
    suspend fun setWater(
        @Query("date") date: String,
        @Body body: WaterSetRequest,
    ): Response<WaterDayDto>

    @GET("v1/water/range")
    suspend fun waterRange(
        @Query("from") from: String,
        @Query("to") to: String,
    ): Response<WaterRangeDto>

    @GET("v1/sleep")
    suspend fun sleep(@Query("date") date: String): Response<SleepDayDto>

    @PUT("v1/sleep")
    suspend fun setSleep(
        @Query("date") date: String,
        @Body body: SleepSetRequest,
    ): Response<SleepDayDto>

    /** Kaydi tamamen kaldirir — 0 yazmaktan FARKLI (bkz. [SleepDayDto.minutes]). */
    @DELETE("v1/sleep")
    suspend fun deleteSleep(@Query("date") date: String): Response<Unit>

    @GET("v1/sleep/range")
    suspend fun sleepRange(
        @Query("from") from: String,
        @Query("to") to: String,
    ): Response<SleepRangeDto>
}
