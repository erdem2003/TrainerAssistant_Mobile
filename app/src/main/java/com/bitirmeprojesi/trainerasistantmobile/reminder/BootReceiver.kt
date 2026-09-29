package com.bitirmeprojesi.trainerasistantmobile.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * `BOOT_COMPLETED` → önbellekten yeniden planlar.
 *
 * ★ BUNUN OLMADIĞI DURUM: ÖZELLİK SESSİZCE ÖLÜR ★
 * Cihaz yeniden başlatıldığında `AlarmManager`'daki TÜM alarmlar silinir —
 * bu Android'in kendi davranışı. Bu receiver olmadan kullanıcı "hatırlatmalar
 * açık" görür ama telefonu bir kez yeniden başlattığı andan itibaren hiçbir
 * bildirim gelmez, ve bunu fark etmesinin hiçbir yolu yok.
 *
 * AĞ ÇAĞRISI YAPILMIYOR: `ReminderStore`'daki önbellek kullanılıyor. Reboot
 * anında internet olmayabilir; olsa bile kullanıcıyı bir ağ çağrısı için
 * bekletmek gereksiz — bayat veriyle planlamanın bedeli en kötü ihtimalle
 * fazladan/eksik bir hatırlatma (bkz. `ReminderStore` başlık yorumu).
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var coordinator: ReminderCoordinator

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        com.bitirmeprojesi.trainerasistantmobile.ui.report.WeeklyReportAlarm.schedule(context)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                coordinator.rescheduleFromCache()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
