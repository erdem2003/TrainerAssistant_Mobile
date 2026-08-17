package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.PlanApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanDayUpdateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanItemDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanItemUpdateDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

/** Programin tek kalemi — hedef ve gerceklesen birlikte. */
data class PlanItem(
    val id: String,
    val exerciseId: String,
    val targetReps: Int,
    val doneReps: Int,
    val scheduledTime: LocalTime?,
    val completed: Boolean,
) {
    /** `0f..1f`. Hedefi asmak cubugu tasirmamali. */
    val progress: Float
        get() = if (targetReps <= 0) 0f
        else (doneReps.toFloat() / targetReps).coerceIn(0f, 1f)

    /** Kalan tekrar. Hedef asildiysa 0. */
    val remaining: Int get() = (targetReps - doneReps).coerceAtLeast(0)
}

/** Bir gunun programi. */
data class PlanDay(
    val date: LocalDate,
    val items: List<PlanItem>,
    val completed: Boolean,
) {
    val isEmpty: Boolean get() = items.isEmpty()

    companion object {
        fun empty(date: LocalDate) = PlanDay(date, emptyList(), completed = false)
    }
}

/** Gun seridi isareti. */
data class PlanDayMark(
    val date: LocalDate,
    val itemCount: Int,
    val completedCount: Int,
    val completed: Boolean,
)

/**
 * Gunluk program islemlerinin tek giris noktasi.
 *
 * DTO ↔ ALAN MODELI DONUSUMU BURADA — `UserRepository` ile ayni desen.
 * ViewModel'ler `PlanItemDto` gormuyor; `LocalDate`/`LocalTime` ile calisiyorlar.
 *
 * ★ SAAT DILIMI FARKI TEK YERDE HESAPLANIYOR ★
 * Her cagriya elle gecirilse biri mutlaka unutulurdu ve o cagrida gun siniri
 * UTC'ye kayardi — geceyarisindan sonra yapilan antrenman bir onceki gune
 * yazilirdi. Sunucunun bu degere ihtiyaci var cunku `workouts.started_at` UTC ve
 * kullanicinin takvimini bilmiyor.
 */
@Singleton
class PlanRepository @Inject constructor(
    private val api: PlanApi,
    private val gson: Gson,
) {
    suspend fun day(date: LocalDate): ApiResult<PlanDay> =
        when (val result = safeApiCall(gson) { api.day(date.toString(), offsetMinutes()) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain(date))
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun save(date: LocalDate, items: List<PlanItem>): ApiResult<PlanDay> {
        val body = PlanDayUpdateRequest(
            items = items.map {
                PlanItemUpdateDto(
                    exerciseId = it.exerciseId,
                    targetReps = it.targetReps,
                    scheduledTime = it.scheduledTime?.toString(),
                )
            },
        )
        return when (
            val result = safeApiCall(gson) {
                api.save(date.toString(), offsetMinutes(), body)
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain(date))
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
    }

    suspend fun marks(from: LocalDate, to: LocalDate): ApiResult<Map<LocalDate, PlanDayMark>> =
        when (
            val result = safeApiCall(gson) {
                api.range(from.toString(), to.toString(), offsetMinutes())
            }
        ) {
            is ApiResult.Success -> ApiResult.Success(
                result.data.days.mapNotNull { dto ->
                    parseDate(dto.date)?.let { date ->
                        date to PlanDayMark(
                            date = date,
                            itemCount = dto.itemCount,
                            completedCount = dto.completedCount,
                            completed = dto.completed,
                        )
                    }
                }.toMap(),
            )

            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    /**
     * Cihazin UTC'ye gore farki, dakika.
     *
     * ANLIK degeri okunuyor (`Instant.now()`), sabit bolge kurali degil: yaz
     * saati uygulanan bolgelerde fark yil icinde degisiyor ve sunucunun istedigi
     * sey "su an gecerli olan" fark.
     */
    private fun offsetMinutes(): Int =
        ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds / 60
}

private fun PlanDayDto.toDomain(fallbackDate: LocalDate) = PlanDay(
    // Sunucu tarihi geri gonderiyor ama ayristirilamazsa istegi attigimiz tarihe
    // duselim: ekranin bos kalmasindan iyidir.
    date = parseDate(date) ?: fallbackDate,
    items = items.map { it.toDomain() },
    completed = completed,
)

private fun PlanItemDto.toDomain() = PlanItem(
    id = id,
    exerciseId = exerciseId,
    targetReps = targetReps,
    doneReps = doneReps,
    scheduledTime = parseTime(scheduledTime),
    completed = completed,
)

private fun parseDate(raw: String): LocalDate? =
    try {
        LocalDate.parse(raw)
    } catch (_: DateTimeParseException) {
        null
    }

/**
 * `"08:30:00"` → [LocalTime].
 *
 * BICIM BOZUKSA `null` DONER, COKERTMEZ: saat opsiyonel bir suslemedir ve
 * yuzunden butun program ekraninin acilmamasi kabul edilemez.
 */
private fun parseTime(raw: String?): LocalTime? =
    raw?.let {
        try {
            LocalTime.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
