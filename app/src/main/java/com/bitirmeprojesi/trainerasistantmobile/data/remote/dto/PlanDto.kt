package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * workout-service gunluk program sozlesmesi.
 *
 * SAAT `"HH:mm:ss"` METNI OLARAK TASINIYOR. Sunucu tarafi Postgres `TIME`,
 * Python `datetime.time` ve JSON'da metin. Epoch'a cevirmek anlamsiz olurdu:
 * "08:30" bir AN degil, gunun bir SAATI — hangi gune ait oldugu `date` alaninda.
 *
 * `done_reps` ve `completed` SUNUCUDA hesaplaniyor, plan tablosunda saklanmiyor.
 * Istemci karsilastirmayi tekrarlamiyor; ucun soyledigi dogru kabul ediliyor.
 * Boylece anasayfa, Schedule ve success kontrolu ayni kurali uc kez yazmiyor.
 */

// --- Istek ------------------------------------------------------------------

/**
 * `PUT /v1/plan?date=...` govdesi — TAM DEGISTIRME.
 *
 * Kismi guncelleme yok: ekleme, silme ve siralama tek istekte cozuluyor.
 * `PUT /v1/users/me` ile ayni desen.
 */
data class PlanDayUpdateRequest(
    @SerializedName("items") val items: List<PlanItemUpdateDto>,
)

data class PlanItemUpdateDto(
    @SerializedName("exercise_id") val exerciseId: String,
    /** O gunun TOPLAM hedefi — set basina degil. */
    @SerializedName("target_reps") val targetReps: Int,
    /** `"HH:mm:ss"` ya da `null`. Alarm kurulmuyor, yalnizca gosteriliyor. */
    @SerializedName("scheduled_time") val scheduledTime: String? = null,
)

// --- Yanitlar ---------------------------------------------------------------

data class PlanItemDto(
    @SerializedName("id") val id: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("target_reps") val targetReps: Int,
    /** Hedefi asabilir; kirpma GOSTERIMDE yapiliyor. */
    @SerializedName("done_reps") val doneReps: Int,
    @SerializedName("scheduled_time") val scheduledTime: String?,
    @SerializedName("completed") val completed: Boolean,
)

data class PlanDayDto(
    /** `"YYYY-MM-DD"` — kullanicinin YEREL gunu. */
    @SerializedName("date") val date: String,
    @SerializedName("items") val items: List<PlanItemDto>,
    /** Kalem yoksa `false`: bos program tamamlanmis sayilmaz. */
    @SerializedName("completed") val completed: Boolean,
)

/** Gun seridi isareti — kalem ayrintisi yok. */
data class PlanDaySummaryDto(
    @SerializedName("date") val date: String,
    @SerializedName("item_count") val itemCount: Int,
    @SerializedName("completed_count") val completedCount: Int,
    @SerializedName("completed") val completed: Boolean,
)

data class PlanRangeDto(
    @SerializedName("days") val days: List<PlanDaySummaryDto>,
)
