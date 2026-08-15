package com.bitirmeprojesi.trainerasistantmobile.data

import android.content.Context
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import kotlinx.coroutines.flow.Flow

/**
 * Antrenman kayitlarina tek giris noktasi.
 *
 * UI'in Room'u dogrudan gormemesi icin var: Phase 10'da uzak senkron eklendiginde
 * degisecek yer burasi olacak, ekranlar degil.
 */
class WorkoutRepository(context: Context) {

    private val dao = WorkoutDatabase.get(context).workoutDao()

    suspend fun save(record: WorkoutRecord) {
        val (session, sets, reps) = record.toRows()
        dao.insertWorkout(session, sets, reps)
    }

    fun observeSessions(): Flow<List<WorkoutSessionEntity>> = dao.observeSessions()

    fun observeRepsBetween(fromMillis: Long, toMillis: Long): Flow<Int> =
        dao.observeRepsBetween(fromMillis, toMillis)

    /** Tek bir oturumun tamami — detay ekrani icin. */
    suspend fun load(session: WorkoutSessionEntity): WorkoutRecord {
        val sets = dao.setsOf(session.id)
        val repsBySet = sets.associate { it.id to dao.repsOf(it.id) }
        return buildRecord(session, sets, repsBySet)
    }
}
