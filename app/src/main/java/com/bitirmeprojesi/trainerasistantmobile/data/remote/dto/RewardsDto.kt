package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/** user-service ödül durumu — `GET /v1/rewards` (Nabız+ ve seri dondurma). */
data class RewardStateDto(
    @SerializedName("plus_active") val plusActive: Boolean,
    @SerializedName("plus_until") val plusUntil: Long?,
    @SerializedName("streak_freezes") val streakFreezes: Int,
    @SerializedName("max_streak_freezes") val maxStreakFreezes: Int,
    @SerializedName("freeze_days") val freezeDays: List<String>,
)

data class StreakFreezeRequest(@SerializedName("date") val date: String)
