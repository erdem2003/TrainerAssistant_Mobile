package com.bitirmeprojesi.trainerasistantmobile.reminder

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `PlannedItem`in JSON'a güvenle yazılabilen karşılığı.
 *
 * `LocalTime`'ı doğrudan Gson'a vermek YOK: varsayılan reflection tabanlı
 * (de)serileştirme `java.time` tiplerinde sürüm bağımlı ve kırılgan. Saat
 * burada düz `"HH:mm"` string'i — aynı biçim sunucuyla haberleşen diğer DTO'ların
 * (`PlanItemDto.scheduledTime`) zaten kullandığı biçim.
 */
private data class CachedItem(
    val exerciseId: String,
    val targetReps: Int,
    val scheduledTime: String?,
    val completed: Boolean,
)

private val Context.reminderDataStore by preferencesDataStore(name = "reminders")

/**
 * A1 — hatırlatma tercihi ve alarm önbelleği.
 *
 * ★ ADR 0009 GERİLİMİ VE ÇÖZÜMÜ ★
 * Alarmın çalması için cihazın "ne zaman, ne için" bilgisini bilmesi gerekiyor.
 * Bu bir TÜRETİLMİŞ ÖNBELLEK: tek yazarı sunucu, uygulama her açılışında ve
 * program her kaydedildiğinde tazeleniyor. Bayatlarsa en kötü sonuç fazladan ya
 * da eksik bir hatırlatma — asla yanlış antrenman verisi değil. `TokenStore`
 * (JWT) ve `VoiceCoach` (konuşma hızı) zaten aynı şekilde yerel; ADR 0009'un
 * yasakladığı şey antrenman verisinin İKİNCİ KOPYASI, bu onun dışında.
 */
@Singleton
class ReminderStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson,
) {
    private val enabledKey = booleanPreferencesKey("enabled")
    private val cacheKey = stringPreferencesKey("snapshot_json")
    private val lastCodesKey = stringPreferencesKey("last_request_codes")

    /** Varsayılan AÇIK: kullanıcı bir program kurduğunda hatırlatılmayı bekler. */
    val enabled: Flow<Boolean> =
        context.reminderDataStore.data.map { it[enabledKey] ?: true }

    suspend fun setEnabled(value: Boolean) {
        context.reminderDataStore.edit { it[enabledKey] = value }
    }

    suspend fun currentlyEnabled(): Boolean =
        context.reminderDataStore.data.first()[enabledKey] ?: true

    /**
     * Bugün + yarının plan kalemleri — reboot sonrası ağsız yeniden planlama için.
     * `savedDate` ile birlikte: cihaz gece yeniden başlarsa "bugün" artık dünün
     * "yarın"ıdır, `BootReceiver` bunu tarihten anlıyor (bkz. [ReminderCoordinator]).
     */
    suspend fun saveSnapshot(today: List<PlannedItem>, tomorrow: List<PlannedItem>, savedDate: LocalDate) {
        val raw = RawSnapshot(today.map { it.toCached() }, tomorrow.map { it.toCached() }, savedDate.toString())
        context.reminderDataStore.edit { it[cacheKey] = gson.toJson(raw) }
    }

    suspend fun loadSnapshot(): Snapshot {
        val raw = context.reminderDataStore.data.first()[cacheKey] ?: return Snapshot.EMPTY
        val parsed = runCatching { gson.fromJson(raw, RawSnapshot::class.java) }.getOrNull()
            ?: return Snapshot.EMPTY
        val date = runCatching { LocalDate.parse(parsed.savedDate) }.getOrNull() ?: return Snapshot.EMPTY
        return Snapshot(
            today = parsed.today.orEmpty().map { it.toPlanned() },
            tomorrow = parsed.tomorrow.orEmpty().map { it.toPlanned() },
            savedDate = date,
        )
    }

    private data class RawSnapshot(
        val today: List<CachedItem>?,
        val tomorrow: List<CachedItem>?,
        val savedDate: String?,
    )

    data class Snapshot(
        val today: List<PlannedItem>,
        val tomorrow: List<PlannedItem>,
        val savedDate: LocalDate?,
    ) {
        companion object {
            val EMPTY = Snapshot(emptyList(), emptyList(), null)
        }
    }

    /** Bir SONRAKİ planlamada hangi eski alarmların iptal edileceğini bilmek için. */
    suspend fun saveLastRequestCodes(codes: List<Int>) {
        context.reminderDataStore.edit { it[lastCodesKey] = codes.joinToString(",") }
    }

    suspend fun lastRequestCodes(): List<Int> {
        val raw = context.reminderDataStore.data.first()[lastCodesKey] ?: return emptyList()
        return raw.split(",").mapNotNull { it.toIntOrNull() }
    }
}

private fun PlannedItem.toCached() = CachedItem(exerciseId, targetReps, scheduledTime?.toString(), completed)

private fun CachedItem.toPlanned() = PlannedItem(
    exerciseId = exerciseId,
    targetReps = targetReps,
    scheduledTime = scheduledTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
    completed = completed,
)
