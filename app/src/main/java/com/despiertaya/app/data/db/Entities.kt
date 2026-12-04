package com.despiertaya.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.math.Difficulty

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val enabled: Boolean = true,
)

@Entity(
    tableName = "alarms",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId")],
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    /** See [com.despiertaya.app.alarm.RepeatDays]. 0 = one-shot. */
    val daysMask: Int = 0,
    val label: String = "",
    val profileId: Long,
    val enabled: Boolean = true,
    val challengeType: ChallengeType = ChallengeType.MATH,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val mathOperations: Int = 3,
    val photoStrictness: PhotoStrictness = PhotoStrictness.NORMAL,
    /** File name of the reference photo inside app-private storage. */
    val referencePhoto: String? = null,
    /** Content of the QR code or barcode registered for the QR challenge. */
    val qrCode: String? = null,
    val sound: AlarmSound = AlarmSound.SIREN,
    val customSoundUri: String? = null,
    val customSoundName: String? = null,
    val escalationEnabled: Boolean = true,
    val skipHolidays: Boolean = false,
    val awakeCheckEnabled: Boolean = true,
    val awakeCheckDelayMinutes: Int = 5,
)

/** One real (non-test) alarm session, used for statistics and the streak. */
@Entity(tableName = "wake_records", indices = [Index("scheduledAt")])
data class WakeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alarmId: Long,
    val scheduledAt: Long,
    val rangAt: Long,
    val solvedAt: Long? = null,
    val wrongAttempts: Int = 0,
    val maxEscalation: Int = 0,
    /** null while the awake check is pending; false if it failed and the alarm rang again. */
    val awakeCheckPassed: Boolean? = null,
    val reRang: Boolean = false,
    val punished: Boolean = false,
)
