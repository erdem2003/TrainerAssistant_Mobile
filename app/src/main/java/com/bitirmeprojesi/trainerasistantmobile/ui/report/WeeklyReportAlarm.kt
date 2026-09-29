package com.bitirmeprojesi.trainerasistantmobile.ui.report

import android.Manifest
import android.app.AlarmManager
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
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import com.google.firebase.auth.FirebaseAuth
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Haftalık rapor hatırlatması: her Pazar 19:00 yerel bildirim, basınca İlerleme
 * açılır. Sunucu push'u DEĞİL — rapor zaten istemcide hesaplanıyor
 * (`WeeklyReport`), bildirimin sunucuya ihtiyacı yok.
 *
 * Alarm her tetiklendiğinde bir sonraki Pazar'a yeniden kurulur; uygulama
 * açılışında ve cihaz yeniden başlayınca da (`BootReceiver`) kurulur.
 */
object WeeklyReportAlarm {
    private const val REQUEST_CODE = 7301
    private val TIME: LocalTime = LocalTime.of(19, 0)

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var next = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).atTime(TIME)
        if (!next.isAfter(now)) next = next.plusWeeks(1)
        val trigger = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending(context))
        } catch (_: SecurityException) {
            // Bazı OEM'ler kısıtlıyor; hatırlatma en iyi çaba.
        }
    }

    private fun pending(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE, Intent(context, WeeklyReportReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class WeeklyReportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WeeklyReportAlarm.schedule(context)
        if (FirebaseAuth.getInstance().currentUser == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("type", PushNavigation.TYPE_WEEKLY_REPORT)
        }
        val tap = PendingIntent.getActivity(context, 7302, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, PushNavigation.CHANNEL_REPORTS)
            .setSmallIcon(R.drawable.ic_stat_nabiz)
            .setContentTitle("Haftalık özetin hazır")
            .setContentText("Tekrarların, temiz oranın ve en sık hatan — geçen haftayla karşılaştır.")
            .setAutoCancel(true)
            .setContentIntent(tap)
            .build()
        NotificationManagerCompat.from(context).notify("weekly-report", 0, notification)
    }
}
