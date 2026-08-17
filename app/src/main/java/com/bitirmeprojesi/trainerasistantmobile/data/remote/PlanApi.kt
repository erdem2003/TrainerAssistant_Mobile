package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanDayUpdateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanRangeDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Query

/**
 * Gunluk program uclari.
 *
 * `WorkoutApi`'DAN AYRI: o arayuz antrenman KAYDINA ait (yazma idempotent,
 * govde buyuk, sayfalama var). Plan bagimsiz bir kaynak ve karistirmak
 * `WorkoutApi`'yi iki isi olan bir arayuze cevirirdi. Ayni Retrofit ornegini
 * paylasiyorlar, yani ek maliyeti yok.
 *
 * `tzOffsetMinutes` HER CAGRIDA GIDIYOR ve gonderilmemesi sessiz bir hata olurdu:
 * sunucu gun sinirini UTC'ye gore hesaplar, geceyarisindan sonra yapilan
 * antrenmanlar yanlis gune yazilir. Varsayilani olmamasi bilincli.
 */
interface PlanApi {

    @GET("v1/plan")
    suspend fun day(
        @Query("date") date: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<PlanDayDto>

    @PUT("v1/plan")
    suspend fun save(
        @Query("date") date: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
        @Body body: PlanDayUpdateRequest,
    ): Response<PlanDayDto>

    @GET("v1/plan/range")
    suspend fun range(
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<PlanRangeDto>
}
