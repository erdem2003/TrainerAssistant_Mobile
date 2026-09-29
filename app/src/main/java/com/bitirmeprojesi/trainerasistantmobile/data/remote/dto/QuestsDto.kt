package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/** `GET /v1/quests` — günün üç görevi, ilerleme, XP ve seviye. */
data class QuestDayDto(
    @SerializedName("date") val date: String,
    @SerializedName("quests") val quests: List<QuestDto>,
    @SerializedName("xp") val xp: Int,
    @SerializedName("level") val level: Int,
    @SerializedName("level_start_xp") val levelStartXp: Int,
    @SerializedName("next_level_xp") val nextLevelXp: Int,
)

data class QuestDto(
    @SerializedName("id") val id: String,
    /** REPS · CLEAN_REPS · SETS · EXERCISE_REPS · ACTIVE_SECONDS — metin istemcide kurulur. */
    @SerializedName("kind") val kind: String,
    @SerializedName("target") val target: Int,
    @SerializedName("progress") val progress: Int,
    @SerializedName("xp") val xp: Int,
    @SerializedName("exercise_id") val exerciseId: String?,
    @SerializedName("completed") val completed: Boolean,
    @SerializedName("claimed") val claimed: Boolean,
)

data class QuestClaimRequest(
    @SerializedName("date") val date: String,
    @SerializedName("quest_id") val questId: String,
    @SerializedName("tz_offset") val tzOffset: Int,
)
