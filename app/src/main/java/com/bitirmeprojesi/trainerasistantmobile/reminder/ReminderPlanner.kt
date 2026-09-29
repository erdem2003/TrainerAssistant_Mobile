package com.bitirmeprojesi.trainerasistantmobile.reminder

import java.time.LocalTime

/** Bir günün planından türetilen, kişiye özel hatırlatma kalemi. */
data class PlannedItem(
    val exerciseId: String,
    val targetReps: Int,
    val scheduledTime: LocalTime?,
    val completed: Boolean,
)

/** Kurulacak tek bir alarm — aynı saatteki kalemler burada BİRLEŞMİŞTİR. */
data class ReminderAlarm(
    val time: LocalTime,
    /** `AlarmManager` `PendingIntent` isteği için deterministik kimlik. */
    val requestCode: Int,
    /** Bildirim gövdesi — "20 şınav, 15 mekik". */
    val body: String,
)

private val EXERCISE_LABELS = mapOf(
    "push_up" to "şınav",
    "sit_up" to "mekik",
    "squat" to "squat",
    "lunge" to "lunge",
    "glute_bridge" to "glute bridge",
)

/**
 * Saf mantık: plan kalemleri + şimdi → hangi alarmlar kurulacak.
 *
 * Android bağımlılığı YOK — `app/src/test` ile emülatörsüz test edilir
 * (CLAUDE.md §1.5 pose-math ile aynı ayrım felsefesi: karar mantığı,
 * platform çağrısından ayrı).
 */
object ReminderPlanner {

    /**
     * @param items Bugünün (veya yarının) plan kalemleri.
     * @param now Şu an — geçmiş saatleri elemek için.
     */
    fun plan(items: List<PlannedItem>, now: LocalTime): List<ReminderAlarm> {
        val grouped = items
            // Saati olmayan kalem hatırlatılmaz — "gün içinde bir ara" demek,
            // ona saat uydurmak kullanıcının koymadığı bir kararı koymak olurdu.
            .filter { it.scheduledTime != null }
            // Tamamlanmış kalem atlanır: bayat veriyle suçlayıcı konuşmaktansa
            // hiç göstermemek daha doğru (CLAUDE.md §2).
            .filter { !it.completed }
            // Geçmiş saat için alarm kurulmaz.
            .filter { it.scheduledTime!! > now }
            .groupBy { it.scheduledTime!! }

        return grouped.entries.sortedBy { it.key }.map { (time, group) ->
            val body = group.joinToString(", ") { item ->
                val label = EXERCISE_LABELS[item.exerciseId] ?: item.exerciseId
                "${item.targetReps} $label"
            }
            ReminderAlarm(
                time = time,
                requestCode = requestCodeFor(time),
                body = body,
            )
        }
    }

    /** Saatten deterministik kimlik: aynı saat her zaman aynı kodu üretir. */
    private fun requestCodeFor(time: LocalTime): Int = time.hour * 100 + time.minute
}
