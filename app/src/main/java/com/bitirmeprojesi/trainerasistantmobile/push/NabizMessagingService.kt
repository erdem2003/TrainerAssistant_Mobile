package com.bitirmeprojesi.trainerasistantmobile.push

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bitirmeprojesi.trainerasistantmobile.MainActivity
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * FCM alıcısı.
 *
 * Uygulama ARKA PLANDAYKEN bildirimi sistem kendisi gösterir (sunucu
 * `notification` alanı gönderiyor), buraya hiç gelmez; basınca `MainActivity`
 * veri alanlarını extra olarak alır. Ön plandayken buraya gelir ve bildirimi
 * biz kurarız — açık olan sohbetin mesajı hariç.
 */
@AndroidEntryPoint
class NabizMessagingService : FirebaseMessagingService() {

    @Inject lateinit var registrar: PushRegistrar
    @Inject lateinit var tokenStore: TokenStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch { if (tokenStore.isLoggedIn.first()) registrar.register(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = message.notification ?: return
        val data = message.data
        if (data["type"] == "CHAT_MESSAGE" && data["conversation_id"] == PushNavigation.activeConversationId) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val open = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            data.forEach { (key, value) -> putExtra(key, value) }
        }
        val tag = data["tag"]
        val pending = PendingIntent.getActivity(
            this, (tag ?: message.messageId ?: "").hashCode(), open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val channel = notification.channelId ?: PushNavigation.CHANNEL_SOCIAL
        val built = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_stat_nabiz)
            .setContentTitle(notification.title)
            .setContentText(notification.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(
                if (channel == PushNavigation.CHANNEL_MESSAGES) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT,
            )
            .build()
        NotificationManagerCompat.from(this).notify(tag, 0, built)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
