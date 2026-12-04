package com.despiertaya.app.data.transfer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AlarmTransferTest {

    private val alarm = AlarmDto(
        hour = 7, minute = 30, daysMask = 31, label = "Clase \"temprano\"", profileId = 1, enabled = true,
        challenge = "BOTH", difficulty = "HARD", mathOperations = 4, photoStrictness = "STRICT", sound = "BEEP",
        escalation = true, skipHolidays = true, awakeCheck = true, awakeDelayMinutes = 5,
    )
    private val file = ExportFile(profiles = listOf(ProfileDto(1, "Clase", true)), alarms = listOf(alarm))

    @Test
    fun exportRoundTrips() {
        assertEquals(file, AlarmTransfer.decode(AlarmTransfer.encode(file)))
    }

    @Test
    fun filesFromOtherAppsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { AlarmTransfer.decode("""{"app":"other","version":1,"profiles":[],"alarms":[]}""") }
        assertThrows(IllegalArgumentException::class.java) { AlarmTransfer.decode("not json at all") }
    }

    @Test
    fun newerFormatVersionsAreRejected() {
        val text = AlarmTransfer.encode(file).replace("\"version\":1", "\"version\":99")
        assertThrows(IllegalArgumentException::class.java) { AlarmTransfer.decode(text) }
    }

    @Test
    fun invalidAlarmsAreDroppedAndValuesClamped() {
        val bad = alarm.copy(hour = 25)
        val weird = alarm.copy(mathOperations = 99, awakeDelayMinutes = 0, label = "x".repeat(500), difficulty = "IMPOSSIBLE")
        val decoded = AlarmTransfer.decode(AlarmTransfer.encode(file.copy(alarms = listOf(bad, weird))))
        assertEquals(1, decoded.alarms.size)
        val a = decoded.alarms.single()
        assertEquals(10, a.mathOperations)
        assertEquals(1, a.awakeDelayMinutes)
        assertEquals(60, a.label.length)
        assertEquals("MEDIUM", a.difficulty)
    }

    @Test
    fun hugeFilesAreRejected() {
        val many = file.copy(alarms = List(AlarmTransfer.MAX_ALARMS + 1) { alarm })
        assertThrows(IllegalArgumentException::class.java) { AlarmTransfer.decode(AlarmTransfer.encode(many)) }
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val text = AlarmTransfer.encode(file).replaceFirst("{", "{\"future\":true,")
        assertEquals(file, AlarmTransfer.decode(text))
    }
}
