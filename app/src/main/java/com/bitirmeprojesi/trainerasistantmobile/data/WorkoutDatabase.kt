package com.bitirmeprojesi.trainerasistantmobile.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Yerel antrenman veritabani.
 *
 * `exportSchema = true`: sema JSON'u depoya yaziliyor. Goc yazarken "onceki sema
 * neydi" sorusunun cevabi olmadan guvenli goc yazilamaz — ve o soru ancak sema
 * DEGISTIKTEN sonra sorulur, yani simdi kaydetmezsek gec kalinir.
 */
@Database(
    entities = [
        WorkoutSessionEntity::class,
        ExerciseSetEntity::class,
        RepEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class WorkoutDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var instance: WorkoutDatabase? = null

        /**
         * Tek ornek.
         *
         * Room'un kendisi thread-safe ama birden fazla ornek acmak ayri baglanti
         * havuzlari ve ayri onbellekler demek; bir yazma digerinin gormedigi bir
         * duruma yol acar.
         */
        fun get(context: Context): WorkoutDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WorkoutDatabase::class.java,
                    "workout.db",
                ).build().also { instance = it }
            }
    }
}
