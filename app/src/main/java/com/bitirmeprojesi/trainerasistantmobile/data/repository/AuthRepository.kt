package com.bitirmeprojesi.trainerasistantmobile.data.repository

import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.AuthApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.AcceptedDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LoginRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LogoutRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.AccountDeleteRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PasswordChangeRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PasswordResetConfirmRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PasswordResetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RegisterRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ResendRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.TokenPairDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.VerifyRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Kimlik islemlerinin tek giris noktasi.
 *
 * ViewModel'ler Retrofit'i, DTO donusumunu ve token saklamayi GORMEZ. Token
 * kaydetme burada yapiliyor cunku "giris basarili" ile "token saklandi" ayri
 * dusunulemez — biri olup digeri olmazsa kullanici giris yaptigini sanip
 * kapida kalir.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
    private val gson: Gson,
) {
    val isLoggedIn: Flow<Boolean> = tokenStore.isLoggedIn

    suspend fun register(email: String, password: String): ApiResult<AcceptedDto> =
        safeApiCall(gson) { api.register(RegisterRequest(email.trim(), password)) }

    /** Dogrulama basarili olursa oturum ACILIR — sunucu token cifti donuyor. */
    suspend fun verify(email: String, code: String): ApiResult<TokenPairDto> =
        safeApiCall(gson) { api.verify(VerifyRequest(email.trim(), code)) }
            .alsoPersist()

    suspend fun resend(email: String): ApiResult<AcceptedDto> =
        safeApiCall(gson) { api.resend(ResendRequest(email.trim())) }

    suspend fun login(email: String, password: String, device: String?): ApiResult<TokenPairDto> =
        safeApiCall(gson) { api.login(LoginRequest(email.trim(), password, device)) }
            .alsoPersist()

    suspend fun requestPasswordReset(email: String): ApiResult<AcceptedDto> =
        safeApiCall(gson) { api.requestPasswordReset(PasswordResetRequest(email.trim())) }

    /** Sifirlama da oturum aciyor: kullanici e-posta erisimini ve yeni parolayi kanitladi. */
    suspend fun confirmPasswordReset(
        email: String,
        code: String,
        newPassword: String,
    ): ApiResult<TokenPairDto> =
        safeApiCall(gson) {
            api.confirmPasswordReset(PasswordResetConfirmRequest(email.trim(), code, newPassword))
        }.alsoPersist()

    suspend fun me(): ApiResult<MeDto> = safeApiCall(gson) { api.me() }

    /** Sunucu tüm oturumları kapatıp yeni çift veriyor — kullanıcı atılmasın diye saklanır. */
    suspend fun changePassword(current: String, new: String): ApiResult<TokenPairDto> =
        safeApiCall(gson) { api.changePassword(PasswordChangeRequest(current, new)) }.alsoPersist()

    /** Başarılıysa yerel token'lar da temizlenir; hesap artık yok. */
    suspend fun deleteAccount(password: String): ApiResult<Unit> {
        val result = safeApiCall(gson) { api.deleteAccount(AccountDeleteRequest(password)) }
        if (result is ApiResult.Success) tokenStore.clear()
        return result
    }

    /**
     * Cikis.
     *
     * Sunucu cagrisi BASARISIZ OLSA BILE yerel token'lar temizleniyor: kullanici
     * "cikis yap" dedikten sonra hala giris yapmis gorunmemeli. Sunucudaki
     * token zaten en fazla 30 gun sonra sonuyor.
     */
    suspend fun logout() {
        val refresh = tokenStore.currentRefresh()
        if (refresh != null) {
            runCatching { api.logout(LogoutRequest(refresh)) }
        }
        tokenStore.clear()
    }

    private suspend fun ApiResult<TokenPairDto>.alsoPersist(): ApiResult<TokenPairDto> {
        if (this is ApiResult.Success) {
            tokenStore.save(data.accessToken, data.refreshToken)
        }
        return this
    }
}
