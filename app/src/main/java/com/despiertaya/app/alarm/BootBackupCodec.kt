package com.despiertaya.app.alarm

import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.challenge.math.Difficulty
import java.util.Base64

/** What is needed to ring an alarm before the first unlock after a reboot (no database access then). */
data class BootBackupEntry(
    val alarmId: Long,
    val at: Long,
    val label: String,
    val difficulty: Difficulty,
    val operations: Int,
    val sound: AlarmSound,
    val escalation: Boolean,
)

/** One entry per line, fields separated by ';'; the free-text label is Base64-encoded. Pure Kotlin. */
object BootBackupCodec {
    private const val FIELDS = 7

    fun encode(entries: List<BootBackupEntry>): String = entries.joinToString("\n") { e ->
        listOf(
            e.alarmId, e.at, e.difficulty.name, e.operations, e.sound.name, e.escalation,
            Base64.getEncoder().encodeToString(e.label.toByteArray(Charsets.UTF_8)),
        ).joinToString(";")
    }

    fun decode(text: String): List<BootBackupEntry> = text.lineSequence().mapNotNull { line ->
        val f = line.split(";")
        if (f.size != FIELDS) return@mapNotNull null
        runCatching {
            BootBackupEntry(
                alarmId = f[0].toLong(),
                at = f[1].toLong(),
                difficulty = Difficulty.valueOf(f[2]),
                operations = f[3].toInt(),
                sound = AlarmSound.valueOf(f[4]),
                escalation = f[5].toBooleanStrict(),
                label = String(Base64.getDecoder().decode(f[6]), Charsets.UTF_8),
            )
        }.getOrNull()
    }.toList()
}
