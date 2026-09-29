package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/** `GET /v1/challenges` — 30 günlük meydan okuma kataloğu ve katılınanlar. */
data class ChallengesDto(
    @SerializedName("catalog") val catalog: List<ChallengeCatalogDto>,
    @SerializedName("active") val active: List<ActiveChallengeDto>,
)

data class ChallengeCatalogDto(
    @SerializedName("id") val id: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("days") val days: Int,
    @SerializedName("start_target") val startTarget: Int,
    @SerializedName("final_target") val finalTarget: Int,
)

data class ActiveChallengeDto(
    @SerializedName("id") val id: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("started_on") val startedOn: String,
    /** Bugün kaçıncı gün (1..30); bittiyse 30'dan büyük. */
    @SerializedName("day_index") val dayIndex: Int,
    @SerializedName("finished") val finished: Boolean,
    @SerializedName("completed_days") val completedDays: Int,
    @SerializedName("work_days") val workDays: Int,
    @SerializedName("days") val days: List<ChallengeDayDto>,
)

data class ChallengeDayDto(
    @SerializedName("date") val date: String,
    @SerializedName("target") val target: Int,
    @SerializedName("done") val done: Int,
    /** REST · DONE · MISSED · TODAY · UPCOMING */
    @SerializedName("status") val status: String,
)

data class ChallengeJoinRequest(
    @SerializedName("date") val date: String,
    @SerializedName("tz_offset") val tzOffset: Int,
)
