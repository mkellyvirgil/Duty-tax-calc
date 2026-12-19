package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeclarationDao {
    @Query("SELECT * FROM saved_declarations ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<SavedDeclarationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedDeclarationEntity): Long

    @Query("DELETE FROM saved_declarations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FxRateDao {
    @Query("SELECT * FROM cached_fx_rates")
    fun observeAll(): Flow<List<CachedFxRateEntity>>

    @Query("SELECT * FROM cached_fx_rates")
    suspend fun getAll(): List<CachedFxRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rates: List<CachedFxRateEntity>)
}

@Dao
interface PreferenceDao {
    @Query("SELECT value FROM app_preferences WHERE key = :key LIMIT 1")
    fun observeValue(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setValue(pref: AppPreferenceEntity)
}
