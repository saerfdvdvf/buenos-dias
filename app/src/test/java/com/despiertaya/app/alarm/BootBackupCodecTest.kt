package com.despiertaya.app.alarm

import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.challenge.math.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Test

class BootBackupCodecTest {

    private val entry = BootBackupEntry(
        alarmId = 42,
        at = 1_793_170_800_000,
        label = "Clase; 7:00 | ñ",
        difficulty = Difficulty.HARD,
        operations = 4,
        sound = AlarmSound.BEEP,
        escalation = true,
    )

    @Test
    fun entriesRoundTripIncludingAwkwardLabels() {
        val list = listOf(entry, entry.copy(alarmId = 7, label = "", sound = AlarmSound.CUSTOM, escalation = false))
        assertEquals(list, BootBackupCodec.decode(BootBackupCodec.encode(list)))
    }

    @Test
    fun emptyOrCorruptInputGivesNoEntries() {
        assertEquals(emptyList<BootBackupEntry>(), BootBackupCodec.decode(""))
        assertEquals(emptyList<BootBackupEntry>(), BootBackupCodec.decode("garbage\nmore;garbage"))
    }

    @Test
    fun corruptLinesAreSkippedButValidOnesKept() {
        val text = BootBackupCodec.encode(listOf(entry)) + "\nnot;a;valid;line"
        assertEquals(listOf(entry), BootBackupCodec.decode(text))
    }
}
