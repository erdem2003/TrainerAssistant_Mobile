package com.bitirmeprojesi.trainerasistantmobile.data

import android.content.Context
import com.bitirmeprojesi.trainerasistant.core.health.UserProfile
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Antrenman kayitlarina tek giris noktasi.
 *
 * UI'in Room'u dogrudan gormemesi icin var: Phase 10'da uzak senkron eklendiginde
 * degisecek yer burasi olacak, ekranlar degil.
 */
class WorkoutRepository(context: Context) {

    private val db = WorkoutDatabase.get(context)
    private val dao = db.workoutDao()
    private val profileDao = db.profileDao()

    suspend fun save(record: WorkoutRecord) {
        val (session, sets, reps) = record.toRows()
        dao.insertWorkout(session, sets, reps)
    }

    fun observeSessions(): Flow<List<WorkoutSessionEntity>> = dao.observeSessions()

    fun observeRepsBetween(fromMillis: Long, toMillis: Long): Flow<Int> =
        dao.observeRepsBetween(fromMillis, toMillis)

    /**
     * Butun kayitlar, tekrar duzeyine kadar.
     *
     * Ilerleme hesaplari (`ProgressStats`) ham tekrarlara ihtiyac duyuyor: form
     * egilimi tekrar basina hata listesinden cikiyor ve SQL toplamlariyla
     * uretilemez. Veri hacmi kucuk (birkac yuz oturum), yuklemek ucuz.
     */
    suspend fun loadAll(): List<WorkoutRecord> =
        observeSessionsOnce().map { load(it) }

    private suspend fun observeSessionsOnce(): List<WorkoutSessionEntity> =
        dao.allSessions()

    /** Profil; hic kaydedilmediyse varsayilanlar. */
    fun observeProfile(): Flow<UserProfile> = profileDao.observe().map { entity ->
        UserProfile(
            weightKg = entity?.weightKg,
            heightCm = entity?.heightCm,
            dailyGoalReps = entity?.dailyGoalReps ?: UserProfile.DEFAULT_DAILY_GOAL,
        )
    }

    suspend fun saveProfile(profile: UserProfile) {
        profileDao.save(
            UserProfileEntity(
                weightKg = profile.weightKg,
                heightCm = profile.heightCm,
                dailyGoalReps = profile.dailyGoalReps,
            )
        )
    }

    /** Tek bir oturumun tamami — detay ekrani icin. */
    suspend fun load(session: WorkoutSessionEntity): WorkoutRecord {
        val sets = dao.setsOf(session.id)
        val repsBySet = sets.associate { it.id to dao.repsOf(it.id) }
        return buildRecord(session, sets, repsBySet)
    }
}
