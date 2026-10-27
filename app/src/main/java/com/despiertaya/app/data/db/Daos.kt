package com.despiertaya.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY id")
    suspend fun getAll(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun get(id: Long): ProfileEntity?

    @Insert
    suspend fun insert(profile: ProfileEntity): Long

    @Update
    suspend fun update(profile: ProfileEntity)

    @Delete
    suspend fun delete(profile: ProfileEntity)

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour, minute")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour, minute")
    suspend fun getAll(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun get(id: Long): AlarmEntity?

    @Query("SELECT * FROM alarms WHERE id = :id")
    fun observe(id: Long): Flow<AlarmEntity?>

    @Insert
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE alarms SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("SELECT referencePhoto FROM alarms WHERE referencePhoto IS NOT NULL")
    suspend fun referencePhotos(): List<String>

    @Query("DELETE FROM alarms")
    suspend fun deleteAll()
}

@Dao
interface WakeRecordDao {
    @Query("SELECT * FROM wake_records ORDER BY scheduledAt")
    fun observeAll(): Flow<List<WakeRecordEntity>>

    @Query("SELECT * FROM wake_records ORDER BY scheduledAt")
    suspend fun getAll(): List<WakeRecordEntity>

    @Query("SELECT * FROM wake_records WHERE id = :id")
    suspend fun get(id: Long): WakeRecordEntity?

    @Query("SELECT * FROM wake_records WHERE alarmId = :alarmId AND scheduledAt = :scheduledAt LIMIT 1")
    suspend fun find(alarmId: Long, scheduledAt: Long): WakeRecordEntity?

    @Insert
    suspend fun insert(record: WakeRecordEntity): Long

    @Update
    suspend fun update(record: WakeRecordEntity)

    @Query("DELETE FROM wake_records")
    suspend fun deleteAll()
}
