package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistant.core.health.ExerciseEnergy
import com.bitirmeprojesi.trainerasistant.core.health.HealthMetrics
import com.bitirmeprojesi.trainerasistant.core.progress.ProgressStats
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.StatsApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.DailyStatsDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

/** Bir gunun tek egzersize ait kirilimi. */
data class ExerciseDayStats(
    val exerciseId: String,
    val sets: Int,
    val reps: Int,
    val repsWithErrors: Int,
    val activeSeconds: Float,
)

/** Bir gunun toplamlari. */
data class DayStats(
    val date: LocalDate,
    val workouts: Int,
    val sets: Int,
    val reps: Int,
    val repsWithErrors: Int,
    val activeSeconds: Float,
    val byExercise: List<ExerciseDayStats>,
    /** `FormError` adi → o gun kac tekrarda goruldu. */
    val formErrors: Map<String, Int>,
) {
    /**
     * O gunun kalori tahmini.
     *
     * ★ EGZERSIZ BASINA AYRI HESAPLANIYOR ★
     * MET egzersize gore degisiyor (bkz. [ExerciseEnergy]). Gunun toplam
     * suresini tek bir MET ile carpmak, ileride dusuk yogunluklu bir egzersiz
     * eklendiginde (ornegin plank) sistematik hata uretirdi.
     *
     * Kilo yoksa `null` — varsayilan bir kilo atamak tamamen hayali bir sayi
     * uretmek olurdu.
     */
    fun calories(weightKg: Float?): Float? {
        if (weightKg == null || weightKg <= 0f) return null
        return byExercise.sumOf { item ->
            val kcal = HealthMetrics.estimatedCalories(
                weightKg = weightKg,
                activeSeconds = item.activeSeconds,
                met = ExerciseEnergy.metFor(item.exerciseId),
            ) ?: 0f
            kcal.toDouble()
        }.toFloat()
    }

    /** Hesap `:core`'da — bkz. [ProgressStats.cleanRepRatio]. */
    val cleanRepRatio: Float
        get() = ProgressStats.cleanRepRatio(reps, repsWithErrors) ?: 0f
}

/**
 * Gunluk toplamlarin tek giris noktasi.
 *
 * ★ KALORI BURADA DEGIL, [DayStats] ICINDE HESAPLANIYOR ★
 * Cunku kilo profilden geliyor ve bu depo profili bilmiyor. Cagiran taraf
 * kiloyu verip kaloriyi aliyor; boylece kullanici kilosunu guncelledigi anda
 * BUTUN gecmis yeniden hesaplaniyor — saklansaydi eski kayitlar sessizce
 * yanlislasirdi (ADR 0010).
 */
@Singleton
class StatsRepository @Inject constructor(
    private val api: StatsApi,
    private val gson: Gson,
) {
    suspend fun daily(from: LocalDate, to: LocalDate): ApiResult<List<DayStats>> =
        when (
            val result = safeApiCall(gson) {
                api.daily(from.toString(), to.toString(), offsetMinutes())
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /** Cihazin UTC'ye gore ANLIK farki, dakika. Yaz saatinde deger degisiyor. */
    private fun offsetMinutes(): Int =
        ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60
}

private fun DailyStatsDto.toDomain(): List<DayStats> = days.mapNotNull { day ->
    val date = try {
        LocalDate.parse(day.date)
    } catch (_: DateTimeParseException) {
        // Ayristirilamayan tarih ATILIYOR: gunu bilinmeyen bir toplam grafige
        // yerlestirilemez ve bugune varsaymak yanlis gune yazmak olurdu.
        return@mapNotNull null
    }

    DayStats(
        date = date,
        workouts = day.workouts,
        sets = day.sets,
        reps = day.reps,
        repsWithErrors = day.repsWithErrors,
        activeSeconds = day.activeSeconds,
        byExercise = day.byExercise.map {
            ExerciseDayStats(
                exerciseId = it.exerciseId,
                sets = it.sets,
                reps = it.reps,
                repsWithErrors = it.repsWithErrors,
                activeSeconds = it.activeSeconds,
            )
        },
        formErrors = day.formErrors,
    )
}
