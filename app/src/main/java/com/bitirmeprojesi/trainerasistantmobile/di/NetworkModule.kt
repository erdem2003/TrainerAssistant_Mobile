package com.bitirmeprojesi.trainerasistantmobile.di

import android.content.Context
import com.bitirmeprojesi.trainerasistantmobile.BuildConfig
import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.bitirmeprojesi.trainerasistantmobile.data.remote.AnalyticsFeatureApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.AuthApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.FeatureProfileApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.HealthApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.PlanApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ChatApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.SocialApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.StatsApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.UserApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.WorkoutApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.AuthInterceptor
import com.bitirmeprojesi.trainerasistantmobile.data.remote.TokenAuthenticator
import com.google.gson.Gson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

/**
 * Ag ve DI baglantilari.
 *
 * IKI AYRI OkHttpClient VAR ve bu bilincli:
 *
 *   "refresh"  → Authenticator YOK. Token yenileme cagrisi bunu kullaniyor.
 *   varsayilan → Authenticator VAR. Diger tum cagrilar bunu kullaniyor.
 *
 * Tek istemci olsaydi yenileme cagrisinin kendi 401'i yine Authenticator'i
 * tetikler ve sonsuz donguye girerdi.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TIMEOUT_SECONDS = 20L

    @Provides
    @Singleton
    fun provideGson(): Gson = Gson()

    @Provides
    @Singleton
    fun provideTokenStore(@ApplicationContext context: Context): TokenStore =
        TokenStore(context)

    @Provides
    @Singleton
    fun provideLogging(): HttpLoggingInterceptor = HttpLoggingInterceptor().apply {
        // Sadece debug'da govde loglaniyor. Uretimde parola ve token log'a
        // dusmemeli (service-contract §11 ile ayni kural).
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    /** Yenileme icin: Authenticator YOK. */
    @Provides
    @Singleton
    @Named("refresh")
    fun provideRefreshClient(logging: HttpLoggingInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    @Named("refresh")
    fun provideRefreshApi(
        @Named("refresh") client: OkHttpClient,
        gson: Gson,
    ): AuthApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideOkHttp(
        authInterceptor: AuthInterceptor,
        authenticator: TokenAuthenticator,
        logging: HttpLoggingInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .authenticator(authenticator)
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, gson: Gson): Retrofit =
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    /**
     * Ayni Retrofit ornegini paylasiyor.
     *
     * user-service farkli bir konteyner ama AYNI kapidan (api-gateway) geciliyor
     * — base URL, interceptor ve token yenileme zinciri ortak. Servis basina ayri
     * Retrofit kurmak, token yenilemenin de servis basina ayri calismasi ve iki
     * ayri yenileme yarisinin olusmasi demekti.
     */
    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi = retrofit.create(UserApi::class.java)

    @Provides
    @Singleton
    fun provideWorkoutApi(retrofit: Retrofit): WorkoutApi =
        retrofit.create(WorkoutApi::class.java)

    @Provides
    @Singleton
    fun providePlanApi(retrofit: Retrofit): PlanApi = retrofit.create(PlanApi::class.java)

    @Provides
    @Singleton
    fun provideStatsApi(retrofit: Retrofit): StatsApi = retrofit.create(StatsApi::class.java)

    /**
     * `health-service` AYRI BIR KONTEYNER ama ayni Retrofit ornegini paylasiyor:
     * cagri yine api-gateway'den geciyor, yani base URL, interceptor ve token
     * yenileme zinciri ortak.
     */
    @Provides
    @Singleton
    fun provideHealthApi(retrofit: Retrofit): HealthApi =
        retrofit.create(HealthApi::class.java)

    /** B1 hata dağılımı + A2 rozetler — `analytics-service`. */
    @Provides
    @Singleton
    fun provideAnalyticsFeatureApi(retrofit: Retrofit): AnalyticsFeatureApi =
        retrofit.create(AnalyticsFeatureApi::class.java)

    /** B6 vücut ölçüsü + D1 kalibrasyon — `user-service`. */
    @Provides
    @Singleton
    fun provideFeatureProfileApi(retrofit: Retrofit): FeatureProfileApi =
        retrofit.create(FeatureProfileApi::class.java)

    /** ADR 0014 — arkadaşlık, gönderi, skor tablosu, `social-service`. */
    @Provides
    @Singleton
    fun provideSocialApi(retrofit: Retrofit): SocialApi = retrofit.create(SocialApi::class.java)

    /** ADR 0014, Faz S6 — konuşma/mesaj HTTP tarafı, `chat-service`. */
    @Provides
    @Singleton
    fun provideChatApi(retrofit: Retrofit): ChatApi = retrofit.create(ChatApi::class.java)

    /**
     * WebSocket için AYRI istemci (ADR 0014, "Soket ömrü ve token süresi").
     *
     * `Authenticator` YOK — bilerek. Soket el sıkışmasında 401 alınırsa bu,
     * `RealtimeClient`'in kendi yeniden-bağlanma durum makinesine GÖRÜNÜR
     * kalmalı: token'ı tazeleyip bilinçli olarak yeniden bağlanacak. Otomatik
     * bir `Authenticator` bu 401'i sessizce yutar ve `RealtimeClient` hiçbir
     * zaman "token bitti" durumuna geçemezdi.
     *
     * `pingInterval`: sunucu tarafındaki `proxy_read_timeout 75s` ile aynı
     * gerekçe — 30 saniyede bir ping, iki kaçırılmış ping olu bağlantıyı
     * belirlemeden önce toparlanma şansı bırakıyor.
     */
    @Provides
    @Singleton
    @Named("ws")
    fun provideWsClient(logging: HttpLoggingInterceptor): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .pingInterval(30, TimeUnit.SECONDS)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
}
