package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistant.core.health.UnitSystem
import com.bitirmeprojesi.trainerasistant.core.health.UserProfile
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.UserApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileUpdateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Profil islemlerinin tek giris noktasi.
 *
 * DTO ↔ ALAN MODELI DONUSUMU BURADA. ViewModel'ler `ProfileDto` gormuyor;
 * `core`'daki [UserProfile] ile calisiyorlar. Sebep: sunucu sozlesmesi
 * degistiginde (alan eklendi, ad degisti) degisiklik tek dosyada kaliyor.
 *
 * BILINMEYEN ENUM DEGERI COKERTMEZ. Sunucuya ileride yeni bir hedef turu
 * eklenirse `valueOf` `IllegalArgumentException` firlatirdi ve profil ekrani
 * acilmazdi. Burada bilinmeyen deger `null`'a dusuyor — kullanici hedefini
 * tekrar secebilir, uygulama calismaya devam eder.
 */
@Singleton
class UserRepository @Inject constructor(
    private val api: UserApi,
    private val gson: Gson,
) {
    suspend fun getProfile(): ApiResult<UserProfile> =
        when (val result = safeApiCall(gson) { api.getProfile() }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }

    suspend fun saveProfile(
        profile: UserProfile,
        onboardingCompleted: Boolean,
    ): ApiResult<UserProfile> {
        val request = ProfileUpdateRequest(
            sex = profile.sex?.name,
            age = profile.age,
            weightKg = profile.weightKg,
            heightCm = profile.heightCm,
            goal = profile.goal?.name,
            unitSystem = profile.unitSystem.name,
            dailyGoalReps = profile.dailyGoalReps,
            onboardingCompleted = onboardingCompleted,
        )

        return when (val result = safeApiCall(gson) { api.updateProfile(request) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.toDomain())
            is ApiResult.Failure -> result
            is ApiResult.NetworkError -> result
        }
    }
}

private fun ProfileDto.toDomain(): UserProfile = UserProfile(
    sex = sex.toEnumOrNull<Sex>(),
    age = age,
    weightKg = weightKg,
    heightCm = heightCm,
    goal = goal.toEnumOrNull<FitnessGoal>(),
    unitSystem = unitSystem.toEnumOrNull<UnitSystem>() ?: UnitSystem.METRIC,
    dailyGoalReps = dailyGoalReps,
    onboardingCompletedAt = onboardingCompletedAt,
)

/** Bilinmeyen ya da `null` deger icin `null` doner; asla firlatmaz. */
private inline fun <reified T : Enum<T>> String?.toEnumOrNull(): T? =
    this?.let { raw -> enumValues<T>().firstOrNull { it.name == raw } }
