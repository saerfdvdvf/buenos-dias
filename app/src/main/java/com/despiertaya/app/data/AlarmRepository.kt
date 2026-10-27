package com.despiertaya.app.data

import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.db.AppDatabase
import com.despiertaya.app.data.db.ProfileEntity
import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val db: AppDatabase) {
    private val alarms = db.alarmDao()
    private val profiles = db.profileDao()

    fun observeAlarms(): Flow<List<AlarmEntity>> = alarms.observeAll()
    fun observeProfiles(): Flow<List<ProfileEntity>> = profiles.observeAll()
    fun observeAlarm(id: Long): Flow<AlarmEntity?> = alarms.observe(id)

    suspend fun allAlarms(): List<AlarmEntity> = alarms.getAll()
    suspend fun allProfiles(): List<ProfileEntity> = profiles.getAll()
    suspend fun alarm(id: Long): AlarmEntity? = alarms.get(id)
    suspend fun profile(id: Long): ProfileEntity? = profiles.get(id)

    /** Creates the first profile if there is none yet and returns all profiles. */
    suspend fun ensureDefaultProfile(defaultName: String): List<ProfileEntity> {
        if (profiles.count() == 0) profiles.insert(ProfileEntity(name = defaultName))
        return profiles.getAll()
    }

    suspend fun save(alarm: AlarmEntity): Long =
        if (alarm.id == 0L) alarms.insert(alarm) else alarm.id.also { alarms.update(alarm) }

    suspend fun setEnabled(id: Long, enabled: Boolean) = alarms.setEnabled(id, enabled)
    suspend fun delete(id: Long) = alarms.delete(id)

    suspend fun addProfile(name: String): Long = profiles.insert(ProfileEntity(name = name.trim().take(MAX_NAME)))
    suspend fun updateProfile(profile: ProfileEntity) = profiles.update(profile.copy(name = profile.name.trim().take(MAX_NAME)))

    /** Deletes the profile and (by cascade) its alarms. The last profile cannot be deleted. */
    suspend fun deleteProfile(profile: ProfileEntity): Boolean {
        if (profiles.count() <= 1) return false
        profiles.delete(profile)
        return true
    }

    suspend fun referencePhotos(): List<String> = alarms.referencePhotos()

    suspend fun deleteEverything() {
        alarms.deleteAll()
        profiles.getAll().forEach { profiles.delete(it) }
    }

    companion object {
        const val MAX_NAME = 40
        const val MAX_LABEL = 60
    }
}
