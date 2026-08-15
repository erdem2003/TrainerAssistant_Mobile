package com.bitirmeprojesi.trainerasistantmobile.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Kullanici profili — tek satirlik tablo. */
@Dao
interface ProfileDao {

    @Query("SELECT * FROM user_profile WHERE id = ${UserProfileEntity.SINGLE_ROW}")
    fun observe(): Flow<UserProfileEntity?>

    /**
     * `REPLACE`: profil guncellemesi her zaman ustune yazar.
     *
     * Kismi guncelleme (yalnizca kilo) yok cunku ekran alanlarin hepsini birden
     * gonderiyor; iki ayri yol acmak, birinin digerini sessizce sifirlamasi
     * riskini getirirdi.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: UserProfileEntity)
}
