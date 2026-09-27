package com.bitirmeprojesi.trainerasistantmobile.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Sunucu sozlesmesinin istemci karsiligi.
 *
 * SUNUCU snake_case KULLANIYOR, MOBIL camelCase. `service-contract` §7 donusumu
 * ISTEMCIYE birakiyor — sunucu Python'un dogal bicimini koruyor. `@SerializedName`
 * tam bu isi yapiyor; alan adlarini elle esleyerek iki tarafin da kendi dilinde
 * dogal kalmasini sagliyor.
 */

// --- Istekler ---------------------------------------------------------------

data class RegisterRequest(
    val email: String,
    val password: String,
)

data class VerifyRequest(
    val email: String,
    val code: String,
)

data class ResendRequest(
    val email: String,
)

data class LoginRequest(
    val email: String,
    val password: String,
    @SerializedName("device_label") val deviceLabel: String? = null,
)

data class RefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String,
)

data class LogoutRequest(
    @SerializedName("refresh_token") val refreshToken: String,
)

data class PasswordChangeRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("new_password") val newPassword: String,
)

data class AccountDeleteRequest(
    val password: String,
)

data class PasswordResetRequest(
    val email: String,
)

data class PasswordResetConfirmRequest(
    val email: String,
    val code: String,
    @SerializedName("new_password") val newPassword: String,
)

// --- Yanitlar ---------------------------------------------------------------

data class TokenPairDto(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("refresh_token") val refreshToken: String,
    @SerializedName("token_type") val tokenType: String,
    /** Saniye. Istemci suresi dolmadan yenileyebilsin diye. */
    @SerializedName("expires_in") val expiresIn: Int,
)

data class AcceptedDto(
    val status: String,
    val message: String,
)

data class MeDto(
    val id: String,
    val email: String,
    @SerializedName("email_verified") val emailVerified: Boolean,
    val status: String,
    @SerializedName("created_at") val createdAt: Long,
)

/**
 * Sunucunun tek tip hata bicimi (`service-contract` §3).
 *
 * `code` MAKINE ICIN: sabit, cevrilmez, istemci buna gore dallanir.
 * `message` insan icin ve DEGISEBILIR — istemci mesaja gore karar VERMEZ.
 */
data class ApiErrorEnvelope(
    val error: ApiErrorBody?,
)

data class ApiErrorBody(
    val code: String,
    val message: String,
    @SerializedName("correlation_id") val correlationId: String?,
)
