package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SightDao {
    @Query("SELECT * FROM sight_presets ORDER BY isBuiltIn DESC, id ASC")
    fun observeAllPresets(): Flow<List<SightPreset>>

    @Query("SELECT * FROM sight_presets WHERE id = :id LIMIT 1")
    suspend fun getPresetById(id: Long): SightPreset?

    @Query("SELECT COUNT(*) FROM sight_presets")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: SightPreset): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(presets: List<SightPreset>)

    @Update
    suspend fun update(preset: SightPreset)

    @Query("DELETE FROM sight_presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: Long)
}
