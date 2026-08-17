package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.DailyStatsDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Gunluk toplamlar — Istatistik ekraninin veri kaynagi.
 *
 * Su an `workout-service` veriyor; ADR 0006 ileride bu isi
 * `analytics-service`'e taşıyor. O gecis bu ARAYUZU degistirmeyecek: yol ve
 * yanit bicimi ayni, yalnizca gateway'in yonlendirdigi upstream degisecek.
 *
 * `tzOffsetMinutes` HER CAGRIDA ZORUNLU (varsayilani yok): gonderilmemesi
 * sunucunun gun sinirini UTC'ye gore hesaplamasina yol acar ve geceyarisindan
 * sonraki antrenmanlar yanlis gune yazilir.
 */
interface StatsApi {

    @GET("v1/stats/daily")
    suspend fun daily(
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<DailyStatsDto>
}
