package com.bitirmeprojesi.trainerasistantmobile.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Antrenman kaydi sorgulari.
 *
 * `Flow` donen sorgular: gecmis ekrani yeni bir oturum yazilinca kendiliginden
 * tazeleniyor, elle yenileme cagrisi gerekmiyor.
 */
@Dao
interface WorkoutDao {

    /**
     * Bir oturumu tum setleri ve tekrarlariyla yazar.
     *
     * `@Transaction` ZORUNLU: uc tabloya ayri ayri yazarken arada bir hata olursa
     * yarim bir oturum kalir — setleri olmayan bir oturum ya da tekrarlari olmayan
     * bir set. Yarim kayit, hic kayit olmamasindan kotudur cunku sessizce yanlis
     * istatistik uretir.
     */
    @Transaction
    suspend fun insertWorkout(
        session: WorkoutSessionEntity,
        sets: List<ExerciseSetEntity>,
        reps: List<RepEntity>,
    ) {
        insertSession(session)
        insertSets(sets)
        insertReps(reps)
    }

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity)

    @Insert
    suspend fun insertSets(sets: List<ExerciseSetEntity>)

    @Insert
    suspend fun insertReps(reps: List<RepEntity>)

    @Query("SELECT * FROM workout_session ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_session ORDER BY startedAt DESC")
    suspend fun allSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM exercise_set WHERE sessionId = :sessionId ORDER BY orderIndex")
    suspend fun setsOf(sessionId: String): List<ExerciseSetEntity>

    @Query("SELECT * FROM rep WHERE setId = :setId ORDER BY orderIndex")
    suspend fun repsOf(setId: String): List<RepEntity>

    /**
     * Bir gunun toplam tekrari — gunluk hedef gostergesinin (ADIM 20) temeli.
     *
     * Sinir degerleri cagiran tarafta hesaplaniyor: "gun" kavrami saat dilimine
     * bagli ve o bilgi veritabaninin degil, uygulamanin isi.
     */
    @Query(
        "SELECT COALESCE(SUM(totalReps), 0) FROM workout_session " +
            "WHERE startedAt BETWEEN :fromMillis AND :toMillis"
    )
    fun observeRepsBetween(fromMillis: Long, toMillis: Long): Flow<Int>

    /** Henuz gonderilmemis kayitlar — Phase 10'da senkron kuyrugu bunu okuyacak. */
    @Query("SELECT * FROM workout_session WHERE syncState = 'PENDING' ORDER BY startedAt")
    suspend fun pendingSessions(): List<WorkoutSessionEntity>
}
