package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistant.core.pose.FormError
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedRep
import com.bitirmeprojesi.trainerasistant.core.workout.CompletedSet
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.WorkoutApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RepUploadDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.SetUploadDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutPageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutUploadRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Antrenman islemlerinin tek giris noktasi.
 *
 * `:core`'daki [WorkoutRecord] ile ag DTO'lari arasindaki donusum BURADA.
 * Kamera ekrani ve gecmis ekrani DTO gormuyor; ikisi de alan modeliyle
 * calisiyor.
 */
@Singleton
class WorkoutRepository @Inject constructor(
    private val api: WorkoutApi,
    private val gson: Gson,
) {
    /**
     * Antrenmani sunucuya yazar.
     *
     * TEKRAR DENEMEK GUVENLI: `record.id` istemcide uretiliyor ve sunucu ayni
     * id'yi ikinci kez gordugunde yeni kayit acmiyor. Ag koptuysa ayni kaydi
     * tekrar gondermek dogru davranis.
     */
    suspend fun upload(record: WorkoutRecord): ApiResult<WorkoutDetailDto> =
        safeApiCall(gson) { api.upload(record.toRequest()) }

    suspend fun history(limit: Int? = null, cursor: String? = null): ApiResult<WorkoutPageDto> =
        safeApiCall(gson) { api.list(limit, cursor) }

    suspend fun detail(id: String): ApiResult<WorkoutDetailDto> =
        safeApiCall(gson) { api.detail(id) }
}

private fun WorkoutRecord.toRequest() = WorkoutUploadRequest(
    id = id,
    exerciseId = exerciseId,
    startedAt = startedAtMillis,
    endedAt = endedAtMillis,
    sets = sets.map { it.toDto() },
)

private fun CompletedSet.toDto() = SetUploadDto(
    index = index,
    startedAt = startedAtMillis,
    endedAt = endedAtMillis,
    reps = reps.map { it.toDto() },
)

private fun CompletedRep.toDto() = RepUploadDto(
    index = index,
    durationSeconds = durationSeconds,
    eccentricSeconds = eccentricSeconds,
    concentricSeconds = concentricSeconds,
    rom = rom,
    // Enum ADI gonderiliyor, ordinal degil: enum sirasi degisince ordinal
    // sessizce kayar ve eski kayitlar yanlis hataya isaret eder.
    formErrors = formErrors.map(FormError::name),
)
