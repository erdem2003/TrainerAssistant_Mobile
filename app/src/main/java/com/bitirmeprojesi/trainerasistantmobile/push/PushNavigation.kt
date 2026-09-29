package com.bitirmeprojesi.trainerasistantmobile.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bitirmeprojesi.trainerasistantmobile.R

/** Bildirime basınca açılacak yer. */
sealed interface PushTarget {
    data class Chat(val conversationId: String, val peerUserId: String, val peerName: String) : PushTarget
    data object SocialNotifications : PushTarget
    /** Haftalık rapor bildirimi → İlerleme sekmesi. */
    data object Progress : PushTarget
    /** Ana ekran widget'ı → Antrenman sekmesi. */
    data object Workouts : PushTarget
}

/**
 * Bildirim → ekran köprüsü. `MainActivity` intent'ten hedefi okur, `MainShell`
 * gözler ve tüketir. Uygulama ön plandayken açık olan sohbetin bildirimi
 * gösterilmez ([activeConversationId]).
 */
object PushNavigation {
    const val CHANNEL_MESSAGES = "messages"
    const val CHANNEL_SOCIAL = "social"
    const val CHANNEL_REPORTS = "reports"
    const val TYPE_WEEKLY_REPORT = "WEEKLY_REPORT"
    const val TYPE_OPEN_WORKOUTS = "OPEN_WORKOUTS"

    var pending by mutableStateOf<PushTarget?>(null)

    @Volatile
    var activeConversationId: String? = null

    /** FCM tepsi bildirimi veri alanlarını intent extra'sı olarak taşır. */
    fun fromIntent(intent: Intent?): PushTarget? {
        val extras = intent?.extras ?: return null
        return fromData { extras.getString(it) }
    }

    fun fromData(get: (String) -> String?): PushTarget? = when (get("type")) {
        "CHAT_MESSAGE" -> {
            val id = get("conversation_id")
            val peer = get("peer_user_id")
            if (id.isNullOrBlank() || peer.isNullOrBlank()) null
            else PushTarget.Chat(id, peer, get("peer_name").orEmpty())
        }
        "FRIEND_REQUEST", "FRIEND_ACCEPTED", "POST_LIKED", "POST_COMMENTED", "WORKOUT_KUDOS" ->
            PushTarget.SocialNotifications
        TYPE_WEEKLY_REPORT -> PushTarget.Progress
        TYPE_OPEN_WORKOUTS -> PushTarget.Workouts
        else -> null
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MESSAGES, context.getString(R.string.push_channel_messages),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SOCIAL, context.getString(R.string.push_channel_social),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REPORTS, context.getString(R.string.push_channel_reports),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }
}
