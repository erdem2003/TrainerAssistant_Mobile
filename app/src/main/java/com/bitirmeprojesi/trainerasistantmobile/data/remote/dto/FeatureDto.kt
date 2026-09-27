package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * B1 (hata dağılımı) + A2 (rozetler) — `analytics-service`.
 * B6 (vücut ölçüsü) + D1 (kalibrasyon) — `user-service`.
 *
 * Dördü ayrı ekran ama tek dosyada: her biri küçük, kendi DTO dosyasını
 * gerektirecek kadar büyümedi.
 */

// --- B1: hata dağılımı --------------------------------------------------

data class ErrorCountDto(
    @SerializedName("error_name") val errorName: String,
    @SerializedName("occurrences") val occurrences: Int,
)

data class ErrorDistributionDto(
    @SerializedName("total_reps") val totalReps: Int,
    /** En az bir hatası olan tekrar — eski sunucu göndermezse 0. */
    @SerializedName("reps_with_errors") val repsWithErrors: Int = 0,
    @SerializedName("errors") val errors: List<ErrorCountDto>,
)

// --- A2: rozetler ---------------------------------------------------------

data class BadgeDto(
    @SerializedName("id") val id: String,
    @SerializedName("emoji") val emoji: String,
    @SerializedName("label") val label: String,
    @SerializedName("unlocked") val unlocked: Boolean,
    @SerializedName("progress") val progress: Float,
)

data class BadgesDto(
    @SerializedName("badges") val badges: List<BadgeDto>,
    @SerializedName("unlocked_count") val unlockedCount: Int,
)

// --- B6: vücut ölçüsü zaman serisi -----------------------------------------

data class MeasurementSetRequest(
    @SerializedName("weight_kg") val weightKg: Float? = null,
    @SerializedName("waist_cm") val waistCm: Float? = null,
    @SerializedName("arm_cm") val armCm: Float? = null,
)

data class MeasurementDto(
    @SerializedName("date") val date: String,
    @SerializedName("weight_kg") val weightKg: Float?,
    @SerializedName("waist_cm") val waistCm: Float?,
    @SerializedName("arm_cm") val armCm: Float?,
)

data class MeasurementRangeDto(
    @SerializedName("entries") val entries: List<MeasurementDto>,
)

// --- D1: kişisel kalibrasyon (yalnızca saklama, FSM'e bağlı değil) --------

data class CalibrationSetRequest(
    @SerializedName("sample_count") val sampleCount: Int,
    @SerializedName("measured_values") val measuredValues: Map<String, Float>,
)

data class CalibrationDto(
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("sample_count") val sampleCount: Int,
    @SerializedName("measured_values") val measuredValues: Map<String, Float>,
    @SerializedName("calibrated_at") val calibratedAt: Long,
)

data class CalibrationListDto(
    @SerializedName("profiles") val profiles: List<CalibrationDto>,
)
