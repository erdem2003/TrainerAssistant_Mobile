package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.BadgesDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationListDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationSetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ErrorDistributionDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementRangeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementSetRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** `analytics-service` — B1 hata dağılımı + A2 rozetler. */
interface AnalyticsFeatureApi {

    @GET("v1/analytics/errors")
    suspend fun errors(
        @Query("from") from: String,
        @Query("to") to: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
        /** `null` = tüm egzersizler (Retrofit parametreyi hiç göndermez). */
        @Query("exercise") exercise: String? = null,
    ): Response<ErrorDistributionDto>

    @GET("v1/analytics/badges")
    suspend fun badges(
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<BadgesDto>
}

/** `user-service` — B6 vücut ölçüsü + D1 kişisel kalibrasyon. */
interface FeatureProfileApi {

    @PUT("v1/measurements")
    suspend fun setMeasurement(
        @Query("date") date: String,
        @Body body: MeasurementSetRequest,
    ): Response<MeasurementDto>

    @GET("v1/measurements/range")
    suspend fun measurementRange(
        @Query("from") from: String,
        @Query("to") to: String,
    ): Response<MeasurementRangeDto>

    @PUT("v1/calibration/{exerciseId}")
    suspend fun setCalibration(
        @Path("exerciseId") exerciseId: String,
        @Body body: CalibrationSetRequest,
    ): Response<CalibrationDto>

    @GET("v1/calibration")
    suspend fun calibrations(): Response<CalibrationListDto>
}
