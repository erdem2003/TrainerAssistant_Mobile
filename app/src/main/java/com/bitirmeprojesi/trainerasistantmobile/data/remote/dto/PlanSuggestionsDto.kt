package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/** `GET /v1/plan/suggestions` — uyarlanabilir program önerileri. */
data class PlanSuggestionsDto(
    @SerializedName("items") val items: List<PlanSuggestionDto>,
)

data class PlanSuggestionDto(
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("current_target") val currentTarget: Int,
    @SerializedName("suggested_target") val suggestedTarget: Int,
    /** UP · DOWN */
    @SerializedName("direction") val direction: String,
    /** CONSISTENT · MISSED · FORM */
    @SerializedName("reason") val reason: String,
    @SerializedName("hit_rate") val hitRate: Float,
    @SerializedName("clean_ratio") val cleanRatio: Float?,
    @SerializedName("planned_days") val plannedDays: Int,
)

data class ApplySuggestionRequest(
    @SerializedName("date") val date: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("target_reps") val targetReps: Int,
)
