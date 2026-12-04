package com.despiertaya.app.data.transfer

import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.challenge.math.Difficulty
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ProfileDto(val id: Long, val name: String, val enabled: Boolean)

/** An alarm as written to an export file. Reference photos and custom sound files are not exported. */
@Serializable
data class AlarmDto(
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val label: String,
    val profileId: Long,
    val enabled: Boolean,
    val challenge: String,
    val difficulty: String,
    val mathOperations: Int,
    val photoStrictness: String,
    val sound: String,
    val escalation: Boolean,
    val skipHolidays: Boolean,
    val awakeCheck: Boolean,
    val awakeDelayMinutes: Int,
)

@Serializable
data class ExportFile(
    val app: String = APP_ID,
    val version: Int = AlarmTransfer.FORMAT_VERSION,
    val profiles: List<ProfileDto>,
    val alarms: List<AlarmDto>,
)

private const val APP_ID = "open-clock"

/** Files exported before the app was renamed. */
private const val LEGACY_APP_ID = "buenos-dias"

/**
 * Alarms and profiles exported to a JSON file the user keeps (cloud backup is off by design).
 * Imported files are untrusted: sizes are limited, invalid alarms dropped and values clamped.
 */
object AlarmTransfer {
    const val FORMAT_VERSION = 1
    const val MAX_ALARMS = 500
    const val MAX_PROFILES = 50
    private const val MAX_LABEL = 60
    private const val MAX_NAME = 40

    // Defaults (app id, version) must be written so imports can check them.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: ExportFile): String = json.encodeToString(ExportFile.serializer(), file)

    /** @throws IllegalArgumentException when the text is not a valid export of this app. */
    fun decode(text: String): ExportFile {
        val file = try {
            json.decodeFromString(ExportFile.serializer(), text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a valid export file", e)
        }
        require(file.app == APP_ID || file.app == LEGACY_APP_ID) { "Export from another app" }
        require(file.version in 1..FORMAT_VERSION) { "Unsupported export version ${file.version}" }
        require(file.alarms.size <= MAX_ALARMS && file.profiles.size <= MAX_PROFILES) { "Export file too large" }
        return file.copy(
            profiles = file.profiles.map { it.copy(name = it.name.trim().take(MAX_NAME).ifBlank { "?" }) },
            alarms = file.alarms.filter { it.hour in 0..23 && it.minute in 0..59 }.map(::sanitize),
        )
    }

    private fun sanitize(a: AlarmDto) = a.copy(
        daysMask = a.daysMask and 0b1111111,
        label = a.label.take(MAX_LABEL),
        challenge = valid(a.challenge, ChallengeType.entries.map { it.name }, ChallengeType.MATH.name),
        difficulty = valid(a.difficulty, Difficulty.entries.map { it.name }, Difficulty.MEDIUM.name),
        photoStrictness = valid(a.photoStrictness, PhotoStrictness.entries.map { it.name }, PhotoStrictness.NORMAL.name),
        sound = valid(a.sound, AlarmSound.entries.filter { it != AlarmSound.CUSTOM }.map { it.name }, AlarmSound.SIREN.name),
        mathOperations = a.mathOperations.coerceIn(1, 10),
        awakeDelayMinutes = a.awakeDelayMinutes.coerceIn(1, 30),
    )

    private fun valid(value: String, allowed: List<String>, default: String) = if (value in allowed) value else default
}
