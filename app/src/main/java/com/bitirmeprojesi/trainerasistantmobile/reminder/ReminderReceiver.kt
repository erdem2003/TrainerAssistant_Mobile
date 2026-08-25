package com.bitirmeprojesi.trainerasistantmobile.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bitirmeprojesi.trainerasistantmobile.MainActivity
import com.bitirmeprojesi.trainerasistantmobile.R

/**
 * Alarm düşünce bildirimi kurar.
 *
 * ★ METİN BİLGİLENDİRİCİ, SUÇLAYICI DEĞİL ★
 * Bu noktada kalemin gerçekten yapılıp yapılmadığını GÜVENİLİR biçimde bilemeyiz
 * — bilmek için burada bir ağ çağrısı gerekirdi ve `BroadcastReceiver` bunun
 * için doğru yer değil. Bu yüzden metin "programında X var" diyor,
 * "yapmadın" demiyor. Bayat veriyle suçlayıcı konuşmak, doğru yapan kullanıcıyı
 * cezalandırır.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val body = intent.getStringExtra(EXTRA_BODY) ?: return
        ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(context.getString(R.string.reminder_notification_title))
            .setContentText(context.getString(R.string.reminder_notification_body, body))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.reminder_notification_body, body)))
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        // Idempotent: ayni id ile ikinci cagri kanali GUNCELLEMEZ, sessizce yok sayilir.
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val EXTRA_BODY = "body"
        private const val CHANNEL_ID = "workout_reminders"
        private const val NOTIFICATION_ID = 4200
    }
}
