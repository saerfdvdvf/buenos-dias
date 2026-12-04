package com.despiertaya.app.robolectric

import android.content.Context
import com.despiertaya.app.alarm.BootBackupEntry
import com.despiertaya.app.alarm.DirectBootStore
import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.challenge.math.Difficulty
import com.despiertaya.app.widget.NextAlarm
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NextAlarmTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() = DirectBootStore.clear(context)

    private fun entry(id: Long, at: Long) = BootBackupEntry(id, at, "", Difficulty.MEDIUM, 1, AlarmSound.SIREN, true)

    @Test
    fun nothingScheduledShowsNothing() {
        DirectBootStore.save(context, emptyList())
        assertNull(NextAlarm.nextAt(context))
        assertNull(NextAlarm.text(context))
    }

    @Test
    fun picksTheSoonestFutureAlarm() {
        val now = 1_000_000L
        DirectBootStore.save(context, listOf(entry(1, now + 5_000), entry(2, now - 1), entry(3, now + 2_000)))
        assertEquals(now + 2_000, NextAlarm.nextAt(context, now))
    }

    @Test
    fun refreshWithoutWidgetsDoesNotCrash() {
        NextAlarm.refresh(context)
    }
}
