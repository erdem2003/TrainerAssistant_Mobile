package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengeJoinRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ChallengesDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanDayDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanDayUpdateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanRangeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.QuestClaimRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.QuestDayDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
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

    /** Günlük görevler + XP/seviye — plan gibi günün kayıtlarından türetilir (workout-service). */
    @GET("v1/quests")
    suspend fun quests(
        @Query("date") date: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<QuestDayDto>

    @POST("v1/quests/claim")
    suspend fun claimQuest(@Body body: QuestClaimRequest): Response<QuestDayDto>

    /** 30 günlük meydan okumalar — katalog + katılınanların gün gün durumu (kayıtlardan türetilir). */
    @GET("v1/challenges")
    suspend fun challenges(
        @Query("date") date: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<ChallengesDto>

    @POST("v1/challenges/{id}/join")
    suspend fun joinChallenge(@Path("id") id: String, @Body body: ChallengeJoinRequest): Response<ChallengesDto>

    @DELETE("v1/challenges/{id}")
    suspend fun leaveChallenge(@Path("id") id: String): Response<Unit>

    /** Uyarlanabilir program: son 7 günün sonucuna göre hedef önerileri. */
    @GET("v1/plan/suggestions")
    suspend fun suggestions(
        @Query("date") date: String,
        @Query("tz_offset") tzOffsetMinutes: Int,
    ): Response<com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PlanSuggestionsDto>

    @POST("v1/plan/suggestions/apply")
    suspend fun applySuggestion(
        @Body body: com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ApplySuggestionRequest,
    ): Response<PlanDayDto>
}
