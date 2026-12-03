package com.somnia.orbit.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Room table entity persisting user dream journal and sleep quality records.
 */
@Entity(tableName = "sleep_logs")
data class SleepLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAtMillis: Long,
    val durationMinutes: Int,
    val qualityStars: Int,
    val moodKey: String,
    val dreamTitle: String,
    val dreamNote: String,
    val tagsJson: String,
    val sceneUsed: String
)

/**
 * Room table entity persisting user-customized multi-channel soundscape mixes.
 */
@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val subtitle: String,
    val accentHex: Long,
    val volumesJson: String,
    val pansJson: String,
    val createdAtMillis: Long
)

/**
 * Data access object for dream journal CRUD queries.
 */
@Dao
interface SleepLogDao {
    @Query("SELECT * FROM sleep_logs ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SleepLogEntity>>

    @Query("SELECT COUNT(*) FROM sleep_logs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SleepLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SleepLogEntity>)

    @Query("DELETE FROM sleep_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sleep_logs")
    suspend fun deleteAll()
}

/**
 * Data access object for custom mix presets.
 */
@Dao
interface CustomPresetDao {
    @Query("SELECT * FROM custom_presets ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CustomPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomPresetEntity)

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deleteById(id: String)
}

/**
 * Local Room database for Somnia Orbit dream journal and custom sound mixes.
 */
@Database(
    entities = [SleepLogEntity::class, CustomPresetEntity::class],
    version = 1,
    exportSchema = true
)
abstract class SomniaDatabase : RoomDatabase() {
    abstract fun sleepLogDao(): SleepLogDao
    abstract fun customPresetDao(): CustomPresetDao
}
