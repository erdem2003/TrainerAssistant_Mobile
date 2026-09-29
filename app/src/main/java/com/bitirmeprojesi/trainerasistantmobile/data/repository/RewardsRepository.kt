package com.bitirmeprojesi.trainerasistantmobile.data.repository

import android.app.Activity
import com.bitirmeprojesi.trainerasistantmobile.ads.Ads
import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.UserApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RedeemReferralRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ReferralDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RewardStateDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.StreakFreezeRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Ödül türleri — sunucudaki `custom_data` değerleriyle AYNI. */
enum class RewardType(val key: String) { PLUS("plus"), FREEZE("freeze") }

data class Rewards(
    val plusActive: Boolean = false,
    val plusUntilEpochMs: Long? = null,
    val streakFreezes: Int = 0,
    val maxStreakFreezes: Int = 2,
    val freezeDays: Set<LocalDate> = emptySet(),
)

/**
 * "Nabız+" ve seri dondurma (ödüllü reklam). Ödeme sistemi yok.
 *
 * ★ ÖDÜL SUNUCUDA ★ Video bitince ödülü İSTEMCİ yazmıyor: AdMob sunucuya imzalı
 * SSV isteği atıyor, ödül orada veriliyor. İstemci yalnız durumu okuyor; bu yüzden
 * izlemenin ardından durum birkaç saniye yoklanıyor (SSV genelde 1-3 sn'de gelir).
 */
@Singleton
class RewardsRepository @Inject constructor(
    private val api: UserApi,
    private val tokenStore: TokenStore,
    private val gson: Gson,
) {
    private val _state = MutableStateFlow(Rewards())
    val state: StateFlow<Rewards> = _state.asStateFlow()

    suspend fun refresh(): Rewards? =
        (safeApiCall(gson) { api.getRewards() } as? ApiResult.Success)?.data?.let(::apply)

    /**
     * Ödüllü videoyu gösterir; izleme tamamlanınca ödülün sunucuya düşmesini bekler.
     * Dönüş: ödül alındıysa `true`. Video hazır değilse ya da yarıda kapatıldıysa `false`.
     */
    suspend fun watchFor(activity: Activity, type: RewardType): Boolean {
        val userId = tokenStore.nabizUserId() ?: return false
        val before = _state.value
        if (!Ads.showRewarded(activity, type.key, userId)) return false
        repeat(6) {
            delay(2_000)
            val now = refresh() ?: return@repeat
            val granted = when (type) {
                RewardType.PLUS -> (now.plusUntilEpochMs ?: 0) > (before.plusUntilEpochMs ?: 0)
                RewardType.FREEZE -> now.streakFreezes > before.streakFreezes || now.streakFreezes == now.maxStreakFreezes
            }
            if (granted) return true
        }
        return false
    }

    suspend fun useFreeze(day: LocalDate): ApiResult<Rewards> =
        when (val result = safeApiCall(gson) { api.useStreakFreeze(StreakFreezeRequest(day.toString())) }) {
            is ApiResult.Success -> ApiResult.Success(apply(result.data))
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun referral(): ApiResult<ReferralDto> = safeApiCall(gson) { api.getReferral() }

    suspend fun redeemReferral(code: String): ApiResult<ReferralDto> =
        safeApiCall(gson) { api.redeemReferral(RedeemReferralRequest(code.trim())) }

    private fun apply(dto: RewardStateDto): Rewards {
        val rewards = Rewards(
            plusActive = dto.plusActive,
            plusUntilEpochMs = dto.plusUntil,
            streakFreezes = dto.streakFreezes,
            maxStreakFreezes = dto.maxStreakFreezes,
            freezeDays = dto.freezeDays.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet(),
        )
        _state.value = rewards
        // Reklam katmanı Nabız+ açıkken banner ve geçiş reklamı göstermez.
        Ads.plusActive = rewards.plusActive
        return rewards
    }
}
