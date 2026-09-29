package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/** `GET /v1/social/league` — herkese açık haftalık lig grubu. */
data class LeagueDto(
    @SerializedName("week_start") val weekStart: String,
    @SerializedName("ends_at") val endsAt: Long,
    /** BRONZE · SILVER · GOLD · DIAMOND */
    @SerializedName("tier") val tier: String,
    @SerializedName("tiers") val tiers: List<String>,
    @SerializedName("promote_count") val promoteCount: Int,
    @SerializedName("demote_count") val demoteCount: Int,
    @SerializedName("items") val items: List<LeagueEntryDto>,
    @SerializedName("last_result") val lastResult: LeagueResultDto?,
)

data class LeagueEntryDto(
    @SerializedName("rank") val rank: Int,
    @SerializedName("user_id") val userId: String,
    @SerializedName("username") val username: String?,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("avatar_seed") val avatarSeed: String,
    @SerializedName("is_me") val isMe: Boolean,
    @SerializedName("score") val score: Int,
    /** PROMOTE · DEMOTE · STAY */
    @SerializedName("zone") val zone: String,
)

data class LeagueResultDto(
    @SerializedName("week") val week: String,
    @SerializedName("tier_before") val tierBefore: String,
    @SerializedName("tier_after") val tierAfter: String,
    @SerializedName("rank") val rank: Int,
    @SerializedName("group_size") val groupSize: Int,
    @SerializedName("score") val score: Int,
)
