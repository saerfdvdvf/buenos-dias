package com.despiertaya.app.robolectric

import android.content.Context
import android.media.AudioManager
import com.despiertaya.app.alarm.VolumeEnforcer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VolumeEnforcerTest {
    private lateinit var context: Context
    private lateinit var audio: AudioManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        audio = context.getSystemService(AudioManager::class.java)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, 2, 0)
    }

    private fun volume() = audio.getStreamVolume(AudioManager.STREAM_ALARM)
    private fun max() = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)

    @Test
    fun ringsAtMaximumAndRestoresTheUserVolume() {
        val enforcer = VolumeEnforcer(context)
        assertFalse(enforcer.begin())
        assertEquals(max(), volume())
        enforcer.restore()
        assertEquals(2, volume())
    }

    @Test
    fun userVolumeSurvivesAProcessRestartMidAlarm() {
        VolumeEnforcer(context).begin()
        // A new process: a fresh instance knows nothing in memory.
        val restarted = VolumeEnforcer(context)
        assertTrue(volume() == max())
        restarted.begin()
        restarted.restore()
        assertEquals(2, volume())
    }

    @Test
    fun restoreWithoutBeginInThisProcessStillRestores() {
        VolumeEnforcer(context).begin()
        VolumeEnforcer(context).restore()
        assertEquals(2, volume())
    }

    @Test
    fun aRingingOrActiveCallPausesTheAlarm() {
        val enforcer = VolumeEnforcer(context)
        audio.mode = AudioManager.MODE_NORMAL
        assertFalse(enforcer.inCall())
        audio.mode = AudioManager.MODE_IN_CALL
        assertTrue(enforcer.inCall())
        audio.mode = AudioManager.MODE_RINGTONE
        assertTrue(enforcer.inCall())
        audio.mode = AudioManager.MODE_NORMAL
    }
}
