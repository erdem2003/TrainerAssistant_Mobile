package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.DeviceRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ProfileUpdateRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RedeemReferralRequest
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ReferralDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.RewardStateDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.StreakFreezeRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.PUT

/**
 * user-service uclari.
 *
 * `me` bir kaynak kimligi: "istekte bulunan kullanici". Yola gercek `user_id`
 * yazilmiyor — istemcinin baskasinin id'sini deneyebilmesi ve sunucunun her
 * istekte sahiplik kontrolu yapmasi gerekirdi.
 *
 * `Authorization` basligini `AuthInterceptor` ekliyor; burada gorunmuyor.
 */
interface UserApi {

    /** Profil satiri yoksa 404 DEGIL, tum alanlari `null` olan bir profil doner. */
    @GET("v1/users/me")
    suspend fun getProfile(): Response<ProfileDto>

    @PUT("v1/users/me")
    suspend fun updateProfile(@Body body: ProfileUpdateRequest): Response<ProfileDto>

    /** Ödüllü reklam kazanımları. Ödülü AdMob sunucuya doğrudan bildirir (SSV); burası yalnız okur. */
    @GET("v1/rewards")
    suspend fun getRewards(): Response<RewardStateDto>

    @POST("v1/rewards/streak-freeze")
    suspend fun useStreakFreeze(@Body body: StreakFreezeRequest): Response<RewardStateDto>

    /** Davet et, kazan: kendi kodun ve kaç kişinin katıldığı. */
    @GET("v1/referrals/me")
    suspend fun getReferral(): Response<ReferralDto>

    /** Yeni kullanıcı davet kodunu girer; ödül ilk antrenmanda iki tarafa verilir. */
    @POST("v1/referrals/redeem")
    suspend fun redeemReferral(@Body body: RedeemReferralRequest): Response<ReferralDto>

    /** Push bildirimi için FCM token'ı bu hesaba bağlar. */
    @POST("v1/users/me/devices")
    suspend fun registerDevice(@Body body: DeviceRequest): Response<Unit>

    /** Çıkışta token bırakılır; gövdede gider (URL'de token loglanmasın). */
    @HTTP(method = "DELETE", path = "v1/users/me/devices", hasBody = true)
    suspend fun unregisterDevice(@Body body: DeviceRequest): Response<Unit>
}
