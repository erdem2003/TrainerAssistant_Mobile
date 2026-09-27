package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistantmobile.data.remote.AnalyticsFeatureApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.FeatureProfileApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.BadgeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.CalibrationSetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ErrorCountDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeasurementSetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Ana ekranın `tzOffsetMinutes` deseniyle AYNI: StatsRepository §94. */
private fun localTzOffsetMinutes(): Int =
    ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60

data class ErrorDistribution(
    val totalReps: Int,
    val errors: List<ErrorCountDto>,
    val repsWithErrors: Int = 0,
)

/**
 * B1 (hata dağılımı), A2 (rozetler) — `analytics-service`.
 * B6 (vücut ölçüsü), D1 (kalibrasyon) — `user-service`.
 *
 * Dördü ayrı ekranın veri kaynağı ama hepsi küçük — dört ayrı Repository
 * dosyası açmak, WorkoutRepository/HealthRepository gibi gerçekten büyük
 * olanlarla aynı ağırlıkta görünürdü.
 */
@Singleton
class FeatureRepository @Inject constructor(
    private val analyticsApi: AnalyticsFeatureApi,
    private val profileApi: FeatureProfileApi,
    private val gson: Gson,
) {
    // --- B1: hata dağılımı ---------------------------------------------------

    suspend fun errorDistribution(
        from: LocalDate,
        to: LocalDate,
        exerciseId: String? = null,
    ): ApiResult<ErrorDistribution> =
        when (
            val result = safeApiCall(gson) {
                analyticsApi.errors(from.toString(), to.toString(), localTzOffsetMinutes(), exerciseId)
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                ErrorDistribution(result.data.totalReps, result.data.errors, result.data.repsWithErrors),
            )
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    // --- A2: rozetler ----------------------------------------------------------

    suspend fun badges(): ApiResult<List<BadgeDto>> =
        when (val result = safeApiCall(gson) { analyticsApi.badges(localTzOffsetMinutes()) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.badges)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    // --- B6: vücut ölçüsü --------------------------------------------------

    suspend fun setMeasurement(
        date: LocalDate,
        weightKg: Float?,
        waistCm: Float?,
        armCm: Float?,
    ): ApiResult<MeasurementDto> = safeApiCall(gson) {
        profileApi.setMeasurement(date.toString(), MeasurementSetRequest(weightKg, waistCm, armCm))
    }

    /** Aralıkta KAYDI OLAN günler — su/uyku ile aynı ilke, sıfırla doldurulmaz. */
    suspend fun measurementRange(
        from: LocalDate,
        to: LocalDate,
    ): ApiResult<List<MeasurementDto>> =
        when (
            val result = safeApiCall(gson) {
                profileApi.measurementRange(from.toString(), to.toString())
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.entries)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    // --- D1: kişisel kalibrasyon ---------------------------------------------

    suspend fun setCalibration(
        exerciseId: String,
        sampleCount: Int,
        measuredValues: Map<String, Float>,
    ): ApiResult<CalibrationDto> = safeApiCall(gson) {
        profileApi.setCalibration(exerciseId, CalibrationSetRequest(sampleCount, measuredValues))
    }

    suspend fun calibrations(): ApiResult<List<CalibrationDto>> =
        when (val result = safeApiCall(gson) { profileApi.calibrations() }) {
            is ApiResult.Success -> ApiResult.Success(result.data.profiles)
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
}
