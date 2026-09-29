package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * workout-service sozlesmesi.
 *
 * Alanlar `core/workout/WorkoutRecord.kt` ile BIREBIR ayni sekle sahip; tek fark
 * adlandirma (`snake_case`, service-contract §7) ve zaman birimi (epoch ms).
 *
 * Ayri DTO tutmanin sebebi: `WorkoutRecord` `:core`'da ve saf JVM (ADR 0008).
 * Oraya Gson annotation'i koymak, veri sozlesmesini bir serilestirme
 * kutuphanesine baglamak olurdu — bugun Gson, yarin baskasi.
 */

// --- Istek ------------------------------------------------------------------

data class WorkoutUploadRequest(
    /** ISTEMCIDE uretilen UUID. Ayni id iki kez gonderilirse tek kayit olusur. */
    @SerializedName("id") val id: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("started_at") val startedAt: Long,
    @SerializedName("ended_at") val endedAt: Long?,
    @SerializedName("sets") val sets: List<SetUploadDto>,
)

data class SetUploadDto(
    @SerializedName("index") val index: Int,
    @SerializedName("started_at") val startedAt: Long,
    @SerializedName("ended_at") val endedAt: Long,
    @SerializedName("reps") val reps: List<RepUploadDto>,
)

data class RepUploadDto(
    @SerializedName("index") val index: Int,
    @SerializedName("duration_seconds") val durationSeconds: Float,
    @SerializedName("eccentric_seconds") val eccentricSeconds: Float,
    @SerializedName("concentric_seconds") val concentricSeconds: Float,
    @SerializedName("rom") val rom: Float,
    /** `FormError` enum adlari — ordinal DEGIL (service-contract §7). */
    @SerializedName("form_errors") val formErrors: List<String>,
)

// --- Yanitlar ---------------------------------------------------------------

/** Gecmis listesindeki tek satir. Setler ve tekrarlar DAHIL DEGIL. */
data class WorkoutSummaryDto(
    @SerializedName("id") val id: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("started_at") val startedAt: Long,
    @SerializedName("ended_at") val endedAt: Long?,
    @SerializedName("total_sets") val totalSets: Int,
    @SerializedName("total_reps") val totalReps: Int,
    @SerializedName("reps_with_errors") val repsWithErrors: Int,
    /**
     * Setlerin toplam suresi, setler ARASI dinlenme haric.
     *
     * Kalori tahmininin girdisi. `endedAt - startedAt` KULLANILAMAZ: o sure
     * setler arasi dinlenmeyi de kapsiyor ve tahmini birkac kat sisiriyor
     * (`HealthMetrics.estimatedCalories` dokumantasyonu).
     */
    @SerializedName("total_active_seconds") val totalActiveSeconds: Float = 0f,
    /**
     * Bu antrenmandaki en kalabalik setin tekrar sayisi.
     *
     * Kisisel rekor ("tek sette en cok tekrar") icin sunucuda hesaplaniyor:
     * liste yaniti set kirilimini tasimiyor ve her antrenmanin ayrintisini
     * cekmek 200 istek demekti.
     */
    @SerializedName("best_set_reps") val bestSetReps: Int = 0,
    /** 0-100 form puanı; alan eklenmeden önceki kayıtlarda null. */
    @SerializedName("form_score") val formScore: Int? = null,
)

data class WorkoutPageDto(
    @SerializedName("items") val items: List<WorkoutSummaryDto>,
    /** `null` ise son sayfa. Icerigi OPAK — istemci ayristirmaz. */
    @SerializedName("next_cursor") val nextCursor: String?,
)

data class WorkoutDetailDto(
    @SerializedName("id") val id: String,
    @SerializedName("exercise_id") val exerciseId: String,
    @SerializedName("started_at") val startedAt: Long,
    @SerializedName("ended_at") val endedAt: Long?,
    @SerializedName("total_sets") val totalSets: Int,
    @SerializedName("total_reps") val totalReps: Int,
    @SerializedName("sets") val sets: List<SetDetailDto>,
    /** 0-100 (`core/workout/FormScore`); eski kayıtlarda null. */
    @SerializedName("form_score") val formScore: Int? = null,
    /** Bu antrenman egzersizin kişisel en iyi form puanını geçti mi (yazım anında). */
    @SerializedName("personal_record") val personalRecord: Boolean = false,
)

data class SetDetailDto(
    @SerializedName("index") val index: Int,
    @SerializedName("started_at") val startedAt: Long,
    @SerializedName("ended_at") val endedAt: Long,
    @SerializedName("rep_count") val repCount: Int,
    @SerializedName("reps") val reps: List<RepDetailDto>,
)

data class RepDetailDto(
    @SerializedName("index") val index: Int,
    @SerializedName("duration_seconds") val durationSeconds: Float,
    @SerializedName("eccentric_seconds") val eccentricSeconds: Float,
    @SerializedName("concentric_seconds") val concentricSeconds: Float,
    @SerializedName("rom") val rom: Float,
    @SerializedName("form_errors") val formErrors: List<String>,
)

data class ExerciseDto(
    @SerializedName("id") val id: String,
    @SerializedName("display_name") val displayName: String,
    @SerializedName("required_view") val requiredView: String,
)
