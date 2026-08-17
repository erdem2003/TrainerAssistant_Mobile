package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * user-service profil sozlesmesi.
 *
 * ALAN ADLARI `snake_case` (service-contract §7): sunucu Python'un dogal
 * bicimini koruyor, donusum ISTEMCIDE yapiliyor. `@SerializedName` tam da bu
 * donusumun yeri.
 *
 * ENUM'LAR STRING OLARAK TASINIYOR, Kotlin enum olarak degil. Sebep: sunucuya
 * yeni bir hedef turu eklendiginde Gson bilinmeyen bir enum sabitine `null`
 * yazar ve alan sessizce kaybolur. String tasiyip UI katmaninda esleyerek
 * bilinmeyen degeri gorunur tutuyoruz.
 */
data class ProfileDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("sex") val sex: String?,
    @SerializedName("age") val age: Int?,
    @SerializedName("weight_kg") val weightKg: Float?,
    @SerializedName("height_cm") val heightCm: Float?,
    @SerializedName("goal") val goal: String?,
    @SerializedName("unit_system") val unitSystem: String,
    @SerializedName("daily_goal_reps") val dailyGoalReps: Int,
    /** Epoch ms. `null` ise onboarding henuz tamamlanmadi. */
    @SerializedName("onboarding_completed_at") val onboardingCompletedAt: Long?,
    @SerializedName("created_at") val createdAt: Long?,
    @SerializedName("updated_at") val updatedAt: Long?,
)

/**
 * `PUT /v1/users/me` govdesi — TAM DEGISTIRME.
 *
 * Kismi guncelleme (PATCH) yok: onboarding dort adimi tek seferde yaziyor,
 * profil ekrani da elindeki tam degerlerle yaziyor. Bu yuzden ucun kendisi
 * dogal olarak idempotent.
 */
data class ProfileUpdateRequest(
    @SerializedName("sex") val sex: String?,
    @SerializedName("age") val age: Int?,
    @SerializedName("weight_kg") val weightKg: Float?,
    @SerializedName("height_cm") val heightCm: Float?,
    @SerializedName("goal") val goal: String?,
    @SerializedName("unit_system") val unitSystem: String,
    @SerializedName("daily_goal_reps") val dailyGoalReps: Int,
    /**
     * Sunucu bunu gorunce zaman damgasini KENDI koyar.
     *
     * Tarihi istemcinin gondermemesi bilincli: yanlis ayarlanmis bir telefon
     * profili 2035'te tamamlanmis gosterirdi.
     */
    @SerializedName("onboarding_completed") val onboardingCompleted: Boolean,
)
