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

/** `GET /v1/referrals/me` — davet kodu ve sonuçları. */
data class ReferralDto(
    @SerializedName("code") val code: String,
    @SerializedName("invited") val invited: Int,
    @SerializedName("completed") val completed: Int,
    @SerializedName("referred") val referred: Boolean,
    @SerializedName("reward_days") val rewardDays: Int,
)

data class RedeemReferralRequest(@SerializedName("code") val code: String)

/** `POST/DELETE /v1/users/me/devices` — push bildirimi cihaz kaydı. */
data class DeviceRequest(
    @SerializedName("token") val token: String,
    @SerializedName("platform") val platform: String = "android",
)
