package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.AcceptedDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LoginRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.LogoutRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.AccountDeleteRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PasswordChangeRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PasswordResetConfirmRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.PasswordResetRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RefreshRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RegisterRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ResendRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.TokenPairDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.VerifyRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.PUT

/**
 * auth-service uclari.
 *
 * Yollar api-gateway uzerinden gidiyor (`:8080`), servise dogrudan degil —
 * kimlik dogrulamasi ve X-User-Id yazimi orada yapiliyor.
 *
 * `Response<T>` donuluyor, duz `T` degil: sunucunun hata GOVDESINI okumamiz
 * gerekiyor (`ApiErrorEnvelope`). Retrofit duz tipte hata durumunda exception
 * firlatir ve govdeye ulasmak zorlasir.
 */
interface AuthApi {

    @POST("v1/auth/registrations")
    suspend fun register(@Body body: RegisterRequest): Response<AcceptedDto>

    @POST("v1/auth/registrations/verify")
    suspend fun verify(@Body body: VerifyRequest): Response<TokenPairDto>

    @POST("v1/auth/registrations/resend")
    suspend fun resend(@Body body: ResendRequest): Response<AcceptedDto>

    @POST("v1/auth/sessions")
    suspend fun login(@Body body: LoginRequest): Response<TokenPairDto>

    @POST("v1/auth/sessions/refresh")
    suspend fun refresh(@Body body: RefreshRequest): Response<TokenPairDto>

    // Retrofit'in @DELETE'i govde kabul etmiyor; @HTTP ile hasBody = true.
    @HTTP(method = "DELETE", path = "v1/auth/sessions", hasBody = true)
    suspend fun logout(@Body body: LogoutRequest): Response<Unit>

    @POST("v1/auth/password-resets")
    suspend fun requestPasswordReset(@Body body: PasswordResetRequest): Response<AcceptedDto>

    @POST("v1/auth/password-resets/confirm")
    suspend fun confirmPasswordReset(
        @Body body: PasswordResetConfirmRequest,
    ): Response<TokenPairDto>

    /** Oturum açıkken parola değiştirme — tüm oturumlar kapanır, yeni çift döner. */
    @PUT("v1/auth/password")
    suspend fun changePassword(@Body body: PasswordChangeRequest): Response<TokenPairDto>

    /** Hesabı kalıcı siler; parola doğrulaması ister. */
    @HTTP(method = "DELETE", path = "v1/auth/account", hasBody = true)
    suspend fun deleteAccount(@Body body: AccountDeleteRequest): Response<Unit>

    @GET("v1/auth/me")
    suspend fun me(): Response<MeDto>
}
