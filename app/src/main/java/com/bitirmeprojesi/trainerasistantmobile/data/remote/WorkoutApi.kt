package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ExerciseDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutPageDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutUploadRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * workout-service uclari.
 *
 * `upload` UC FARKLI BASARI DURUMU dondurebilir (service-contract §4):
 *   201  ilk yazim
 *   200  ayni id, ayni icerik → mevcut kayit
 *   409  ayni id, FARKLI icerik → gercek cakisma
 *
 * Ilk ikisi de basari. `Response<T>` donuldugu icin `isSuccessful` ikisini de
 * kapsiyor ve istemcinin ayirt etmesine gerek yok — zaten ayni kayda bakiyor.
 */
interface WorkoutApi {

    @POST("v1/workouts")
    suspend fun upload(@Body body: WorkoutUploadRequest): Response<WorkoutDetailDto>

    @GET("v1/workouts")
    suspend fun list(
        @Query("limit") limit: Int? = null,
        @Query("cursor") cursor: String? = null,
    ): Response<WorkoutPageDto>

    @GET("v1/workouts/{id}")
    suspend fun detail(@Path("id") id: String): Response<WorkoutDetailDto>

    /** Korumasiz uc — herkese ayni statik veri. */
    @GET("v1/exercises")
    suspend fun exercises(): Response<List<ExerciseDto>>
}
