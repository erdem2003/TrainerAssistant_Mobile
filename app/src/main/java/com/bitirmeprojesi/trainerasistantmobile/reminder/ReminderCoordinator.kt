package com.bitirmeprojesi.trainerasistantmobile.reminder

import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `ReminderPlanner` + `ReminderScheduler` + `ReminderStore`'u tek giriş
 * noktasında toplar — çağıranlar (ViewModel'ler, `BootReceiver`) üçünü ayrı
 * ayrı bilmek zorunda kalmaz.
 */
@Singleton
class ReminderCoordinator @Inject constructor(
    private val store: ReminderStore,
    private val scheduler: ReminderScheduler,
) {
    /**
     * Uygulama açıldığında veya program kaydedildiğinde çağrılır.
     *
     * `tomorrow` opsiyonel: çağıran taraf yarının programını her zaman ayrıca
     * çekmek zorunda değil — vermezse önbellekteki eski "yarın" korunur,
     * yalnızca "bugün" tazelenir.
     */
    suspend fun reschedule(today: PlanDay, tomorrow: PlanDay? = null) {
        if (!store.currentlyEnabled()) {
            store.saveSnapshot(today.toPlanned(), tomorrow?.toPlanned() ?: store.loadSnapshot().tomorrow, LocalDate.now())
            return
        }

        val todayItems = today.toPlanned()
        val tomorrowItems = tomorrow?.toPlanned() ?: store.loadSnapshot().tomorrow

        val alarms = ReminderPlanner.plan(todayItems, LocalTime.now())
        val previous = store.lastRequestCodes()
        scheduler.schedule(alarms, previousRequestCodes = previous, day = LocalDate.now())
        store.saveLastRequestCodes(alarms.map { it.requestCode })
        store.saveSnapshot(todayItems, tomorrowItems, LocalDate.now())
    }

    suspend fun isEnabled(): Boolean = store.currentlyEnabled()

    /** Kullanıcı ayardan kapattığında: kurulu tüm alarmları söker. */
    suspend fun disable() {
        store.setEnabled(false)
        val previous = store.lastRequestCodes()
        scheduler.cancelAll(previous)
        store.saveLastRequestCodes(emptyList())
    }

    suspend fun enable(today: PlanDay) {
        store.setEnabled(true)
        reschedule(today)
    }

    /**
     * `BootReceiver` çağırır — AĞSIZ.
     *
     * Önbellek DÜNKÜ ise ("bugün" artık dünün "yarın"ı) `tomorrow` listesi
     * kullanılır; önbellek daha da eskiyse (2+ gün) hiçbir şey planlanmaz —
     * bayat bir günün alarmlarını kurmak, hiç kurmamaktan kötüdür.
     */
    suspend fun rescheduleFromCache() {
        if (!store.currentlyEnabled()) return
        val snapshot = store.loadSnapshot()
        val savedDate = snapshot.savedDate ?: return
        val today = LocalDate.now()

        val items = when (savedDate) {
            today -> snapshot.today
            today.minusDays(1) -> snapshot.tomorrow
            else -> return // 2+ gun bayat: guvenilir degil, planlama.
        }

        val alarms = ReminderPlanner.plan(items, LocalTime.now())
        val previous = store.lastRequestCodes()
        scheduler.schedule(alarms, previousRequestCodes = previous, day = today)
        store.saveLastRequestCodes(alarms.map { it.requestCode })
    }
}

private fun PlanDay.toPlanned(): List<PlannedItem> = items.map {
    PlannedItem(
        exerciseId = it.exerciseId,
        targetReps = it.targetReps,
        scheduledTime = it.scheduledTime,
        completed = it.completed,
    )
}
