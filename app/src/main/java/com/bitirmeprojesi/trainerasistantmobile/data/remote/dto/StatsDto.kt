package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * `GET /v1/stats/daily` — Istatistik ekraninin gunluk toplamlari.
 *
 * ★ KALORI SUNUCUDAN GELMIYOR ★
 * Yalnizca `active_seconds` geliyor; kalori istemcide hesaplaniyor
 * (`HealthMetrics.estimatedCalories`). Sebep: kalori kilo ve MET gerektiriyor,
 * kilo `user-service`'te ve MET egzersiz katalogunun bilgisi. Sunucuda
 * hesaplansaydi `workout-service` baska bir servisin verisine bagimli olurdu.
 *
 * Ayrica ADR 0010: kalori SAKLANMAZ, okunurken hesaplanir — kullanici kilosunu
 * guncelledigi anda eski kayitlar sessizce yanlislasirdi.
 */

data class ExerciseDayDto(
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("sets") val sets: Int,
    @SerializedName("reps") val reps: Int,
    @SerializedName("reps_with_errors") val repsWithErrors: Int,
    /** Setlerin toplam suresi — kalori hesabinin girdisi. */
    @SerializedName("active_seconds") val activeSeconds: Float,
)

data class DayStatsDto(
    /** `"YYYY-MM-DD"` — kullanicinin YEREL gunu. */
    @SerializedName("date") val date: String,
    @SerializedName("workouts") val workouts: Int,
    @SerializedName("sets") val sets: Int,
    @SerializedName("reps") val reps: Int,
    @SerializedName("reps_with_errors") val repsWithErrors: Int,
    @SerializedName("active_seconds") val activeSeconds: Float,
    @SerializedName("by_exercise") val byExercise: List<ExerciseDayDto>,
    /** `FormError` adi → o gun kac tekrarda goruldu. */
    @SerializedName("form_errors") val formErrors: Map<String, Int>,
)

/** Yalnizca VERISI OLAN gunler doner; bos gunler istemcide ekleniyor. */
data class DailyStatsDto(
    @SerializedName("days") val days: List<DayStatsDto>,
)
