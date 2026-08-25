package com.bitirmeprojesi.trainerasistantmobile.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `AlarmManager` sarmalayıcısı.
 *
 * ★ YAKLAŞIK ALARM, KESİN ALARM DEĞİL ★
 * `setAndAllowWhileIdle(RTC_WAKEUP, ...)` kullanılıyor:
 *   - `USE_EXACT_ALARM` Play politikasında alarm/takvim uygulamalarına ayrılmış;
 *     bir fitness uygulamasında beyan etmek yayından kaldırılma riski taşıyor.
 *   - `SCHEDULE_EXACT_ALARM` Android 13+'ta varsayılan REDDEDİLMİŞ geliyor;
 *     kullanıcıyı sistem ayarlarına göndermek gerekir — kazanç saniyelik
 *     hassasiyet, bir antrenman hatırlatması için gereksiz.
 *   - `setAndAllowWhileIdle` Doze'u deler ve izin istemez. Birkaç dakika sapma
 *     kabul edilebilir; arayüzde bunu vadetmiyoruz.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /**
     * Bugün için verilen alarmları kurar.
     *
     * @param previousRequestCodes Bir ÖNCEKİ planlamadan kalan kodlar — program
     *   değişip bir saat kalktıysa, o saatin eski alarmı burada iptal edilir.
     *   Yeni listeyle örtüşenler zaten `FLAG_UPDATE_CURRENT` ile üzerine yazılır.
     */
    fun schedule(
        alarms: List<ReminderAlarm>,
        previousRequestCodes: List<Int> = emptyList(),
        day: LocalDate = LocalDate.now(),
    ) {
        val stale = previousRequestCodes - alarms.map { it.requestCode }.toSet()
        cancelAll(stale)

        val zone = ZoneId.systemDefault()
        for (alarm in alarms) {
            val triggerMillis = day.atTime(alarm.time).atZone(zone).toInstant().toEpochMilli()
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(ReminderReceiver.EXTRA_BODY, alarm.body)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                alarm.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } catch (_: SecurityException) {
                // Bazi OEM'ler kisitliyor; sessizce atla — hatirlatma bir garanti
                // degil, en iyi caba (best-effort) bir kolayliktir.
            }
        }
    }

    fun cancelAll(requestCodes: List<Int>) {
        for (code in requestCodes) {
            val intent = Intent(context, ReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.cancel(pending)
        }
    }

}
