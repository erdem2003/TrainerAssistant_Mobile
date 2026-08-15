package com.bitirmeprojesi.trainerasistantmobile.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        UserProfileEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class WorkoutDatabase : RoomDatabase() {

    abstract fun workoutDao(): WorkoutDao

    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile
        private var instance: WorkoutDatabase? = null

        /**
         * 1 -> 2: kullanici profili tablosu.
         *
         * NEDEN `fallbackToDestructiveMigration` DEGIL:
         * O secenek semayi degistirince VERIYI SILER. Kullanicinin antrenman
         * gecmisi geri getirilemez — bir alan eklemek icin odenecek bedel degil.
         * Goc yazmak on satir; veri kaybi kalicidir.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS user_profile (" +
                        "id INTEGER NOT NULL PRIMARY KEY, " +
                        "weightKg REAL, " +
                        "heightCm REAL, " +
                        "dailyGoalReps INTEGER NOT NULL)"
                )
            }
        }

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
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
