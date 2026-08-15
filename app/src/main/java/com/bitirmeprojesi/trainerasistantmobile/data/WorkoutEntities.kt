package com.bitirmeprojesi.trainerasistantmobile.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room varliklari — `core.workout` sozlesmesinin SAKLAMA karsiligi.
 *
 * NEDEN AYNALAMA, NEDEN CEKIRDEK MODELE ANNOTATION DEGIL:
 * `:core` saf JVM (ADR 0008), Room bir Android kutuphanesi. Sozlesme
 * (`WorkoutRecord`, `CompletedSet`, `CompletedRep`) `:core`'da yasiyor ve bir
 * saklama teknolojisine bagli DEGIL — ayni sekil ileride `workout` servisine de
 * gidecek (Phase 10). Buradaki siniflar onlari ayniliyor; donusum `WorkoutMapper`'da.
 *
 * Bedeli bir eslestirme katmani. Karsiligi: veritabani semasini degistirmek API
 * sozlesmesini kendiliginden degistirmiyor, ve tersi.
 *
 * `index` yerine `orderIndex`: `index` SQL'de ayrilmis kelime. Room tirnaklar ama
 * ham SQL yazan bir sonraki kisi tirnaklamayi unutur.
 */

@Entity(tableName = "workout_session")
data class WorkoutSessionEntity(
    /**
     * ISTEMCIDE uretilen UUID.
     *
     * Sunucu uretseydi istemci-sunucu ID eslemesi tutmak gerekirdi. Istemci
     * uretince ayni oturumu iki kez gondermek TEK kayit uretiyor — ADR 0006'daki
     * idempotent consumer kararinin istemci tarafi.
     */
    @PrimaryKey val id: String,
    val exerciseId: String,
    val startedAt: Long,
    val endedAt: Long?,
    /**
     * Toplamlar DENORMALIZE tutuluyor.
     *
     * Gecmis listesi her satir icin alt tablolari saymak zorunda kalmasin diye:
     * 100 oturumluk bir liste 100 ek sorgu demek olurdu. Ham veri yine duruyor,
     * bu yalnizca okuma kolayligi.
     */
    val totalSets: Int,
    val totalReps: Int,
    /** PENDING / SYNCED. Backend yok ama alan simdiden var — sonradan eklemek goc ister. */
    val syncState: String,
)

@Entity(
    tableName = "exercise_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            // Oturum silinince setleri de gider: yetim set anlamsiz veri.
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class ExerciseSetEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    @ColumnInfo(name = "orderIndex") val orderIndex: Int,
    val startedAt: Long,
    val endedAt: Long,
    val repCount: Int,
)

@Entity(
    tableName = "rep",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("setId")],
)
data class RepEntity(
    @PrimaryKey val id: String,
    val setId: String,
    @ColumnInfo(name = "orderIndex") val orderIndex: Int,
    val durationMs: Int,
    val eccentricMs: Int,
    val concentricMs: Int,
    val rom: Float,
    /**
     * Form hatalari virgulle ayrilmis enum adlari.
     *
     * NEDEN AYRI TABLO DEGIL: tekrar basina 0-2 hata var ve bu alan yalnizca
     * okunuyor, uzerinde JOIN ya da filtre yapilmiyor. Ucuncu bir tablo, hicbir
     * sorgunun ihtiyac duymadigi bir normalizasyon olurdu.
     *
     * NEDEN ENUM ADI, ORDINAL DEGIL: ordinal enum sirasi degisince SESSIZCE
     * kayar ve eski kayitlar yanlis hatayi gosterir.
     */
    val formErrors: String,
)

/**
 * Kullanici profili — TEK SATIR.
 *
 * NEDEN TABLO, NEDEN SharedPreferences DEGIL:
 * Bu veri `user` servisine (Phase 10) senkronize olacak. SharedPreferences'ta
 * duran bir sey senkron kuyruguna giremez, sema gocu alamaz ve yedeklenmez.
 * "Ayar" degil, KULLANICI VERISI.
 *
 * Sabit `id = 1`: tek kullanicili bir cihaz uygulamasi. Hesap sistemi geldiginde
 * (Phase 10, anonim profilin devri) bu satir uzak profile baglanacak.
 */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLE_ROW,
    val weightKg: Float?,
    val heightCm: Float?,
    val dailyGoalReps: Int,
) {
    companion object {
        const val SINGLE_ROW = 1
    }
}
