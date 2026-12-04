package com.despiertaya.app.data

import android.content.Context
import android.net.Uri
import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.math.Difficulty
import com.despiertaya.app.container
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.transfer.AlarmDto
import com.despiertaya.app.data.transfer.AlarmTransfer
import com.despiertaya.app.data.transfer.ExportFile
import com.despiertaya.app.data.transfer.ProfileDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Writes alarms and profiles to a user-chosen file and reads them back (adds, never replaces). */
object AlarmExchange {
    private const val MAX_BYTES = 1_000_000

    suspend fun export(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val c = context.container
        val file = ExportFile(
            profiles = c.alarms.allProfiles().map { ProfileDto(it.id, it.name, it.enabled) },
            alarms = c.alarms.allAlarms().map { it.toDto() },
        )
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(AlarmTransfer.encode(file).toByteArray()) }
            ?: error("Cannot write the file")
    }

    /** Returns the number of imported alarms. Throws on an invalid file. */
    suspend fun import(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input -> readAtMost(input, MAX_BYTES + 1) }
            ?: error("Cannot read the file")
        require(bytes.size <= MAX_BYTES) { "File too large" }
        val file = AlarmTransfer.decode(bytes.toString(Charsets.UTF_8))
        val c = context.container
        val ids = file.profiles.associate { it.id to c.alarms.addProfile(it.name) }
        val fallback = c.alarms.allProfiles().first().id
        file.alarms.forEach { c.alarms.save(it.toEntity(ids[it.profileId] ?: fallback)) }
        c.scheduler.rescheduleAll()
        file.alarms.size
    }

    /** Reads up to [limit] bytes (InputStream.readNBytes needs Android 13). */
    private fun readAtMost(input: java.io.InputStream, limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        while (out.size() < limit) {
            val n = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (n < 0) break
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private fun AlarmEntity.toDto() = AlarmDto(
        hour, minute, daysMask, label, profileId, enabled, challengeType.name, difficulty.name, mathOperations,
        photoStrictness.name, if (sound == AlarmSound.CUSTOM) AlarmSound.SIREN.name else sound.name,
        escalationEnabled, skipHolidays, awakeCheckEnabled, awakeCheckDelayMinutes,
    )

    /** Photo and QR challenges need a new reference on this phone, so they start as math. */
    private fun AlarmDto.toEntity(profileId: Long): AlarmEntity {
        val type = ChallengeType.valueOf(challenge)
        return AlarmEntity(
            hour = hour, minute = minute, daysMask = daysMask, label = label, profileId = profileId, enabled = enabled,
            challengeType = if (type == ChallengeType.MATH || type == ChallengeType.AUDIO) type else ChallengeType.MATH,
            difficulty = Difficulty.valueOf(difficulty), mathOperations = mathOperations,
            photoStrictness = PhotoStrictness.valueOf(photoStrictness), sound = AlarmSound.valueOf(sound),
            escalationEnabled = escalation, skipHolidays = skipHolidays, awakeCheckEnabled = awakeCheck,
            awakeCheckDelayMinutes = awakeDelayMinutes,
        )
    }
}
