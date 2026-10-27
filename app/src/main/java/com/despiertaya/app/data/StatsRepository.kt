package com.despiertaya.app.data

import com.despiertaya.app.data.db.AppDatabase
import com.despiertaya.app.data.db.WakeRecordEntity
import kotlinx.coroutines.flow.Flow

class StatsRepository(db: AppDatabase) {
    private val records = db.wakeRecordDao()

    fun observeRecords(): Flow<List<WakeRecordEntity>> = records.observeAll()
    suspend fun all(): List<WakeRecordEntity> = records.getAll()
    suspend fun get(id: Long): WakeRecordEntity? = records.get(id)
    suspend fun find(alarmId: Long, scheduledAt: Long): WakeRecordEntity? = records.find(alarmId, scheduledAt)
    suspend fun insert(record: WakeRecordEntity): Long = records.insert(record)
    suspend fun update(record: WakeRecordEntity) = records.update(record)
    suspend fun wipe() = records.deleteAll()
}
