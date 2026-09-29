package com.bitirmeprojesi.trainerasistantmobile.push

import android.util.Log
import com.bitirmeprojesi.trainerasistantmobile.data.remote.UserApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.DeviceRequest
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * FCM token'ını oturumdaki hesaba bağlar (user-service `devices`).
 *
 * Açılışta her oturumda bir kez + FCM token yenilediğinde çağrılır. Sunucu
 * token'ın özetini doküman kimliği yaptığı için tekrar kayıt zararsız; aynı
 * telefonda hesap değişince token yeni hesaba taşınır.
 */
@Singleton
class PushRegistrar @Inject constructor(
    private val api: UserApi,
) {
    suspend fun register(token: String? = null) {
        runCatching {
            val value = token ?: FirebaseMessaging.getInstance().token.await()
            api.registerDevice(DeviceRequest(value))
        }.onFailure { Log.w(TAG, "push kaydı başarısız", it) }
    }

    /** Çıkıştan ÖNCE çağrılmalı: istek hâlâ geçerli kimlikle gitmeli. */
    suspend fun unregister() {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            api.unregisterDevice(DeviceRequest(token))
        }.onFailure { Log.w(TAG, "push kaydı silinemedi", it) }
    }

    private companion object {
        const val TAG = "PushRegistrar"
    }
}
