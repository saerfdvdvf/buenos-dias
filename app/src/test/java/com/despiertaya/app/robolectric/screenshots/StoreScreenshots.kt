package com.despiertaya.app.robolectric.screenshots

import android.graphics.Bitmap
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.graphics.drawable.toBitmap
import com.despiertaya.app.MainActivity
import com.despiertaya.app.R
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.RepeatDays
import com.despiertaya.app.alarm.RingingSession
import com.despiertaya.app.challenge.ChallengePlan
import com.despiertaya.app.challenge.ChallengeStep
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.challenge.math.Difficulty
import com.despiertaya.app.challenge.math.MathGenerator
import com.despiertaya.app.challenge.math.MathSession
import com.despiertaya.app.challenge.PhotoStrictness
import com.despiertaya.app.container
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.db.WakeRecordEntity
import com.despiertaya.app.ui.editor.AlarmEditorScreen
import com.despiertaya.app.ui.editor.AlarmEditorViewModel
import com.despiertaya.app.ui.editor.AwakeCheckSection
import com.despiertaya.app.ui.editor.ChallengeSection
import com.despiertaya.app.ui.ringing.MathChallenge
import com.despiertaya.app.ui.ringing.RingingScreen
import com.despiertaya.app.ui.stats.StatsScreen
import com.despiertaya.app.ui.stats.StatsViewModel
import com.despiertaya.app.ui.theme.DespiertaYaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/**
 * Store and README screenshots, rendered from the real screens with sample data.
 * Skipped in normal test runs; `./gradlew testDebugUnitTest -Pscreenshots` records them into fastlane/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class StoreScreenshots {

    @Test fun english() = record("en", "en-US")

    @Test fun spanish() = record("es", "es-ES")

    /** 512 px store icon drawn from the adaptive launcher icon. */
    @Test
    fun icon() {
        assumeTrue(System.getProperty("roborazzi.test.record") == "true")
        val app = RuntimeEnvironment.getApplication()
        val bitmap = app.getDrawable(R.mipmap.ic_launcher)!!.toBitmap(512, 512)
        val file = File("../fastlane/metadata/android/en-US/images/icon.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun record(qualifier: String, locale: String) {
        assumeTrue(System.getProperty("roborazzi.test.record") == "true")
        RuntimeEnvironment.setQualifiers("+$qualifier")
        val app = RuntimeEnvironment.getApplication()
        val c = app.container
        runBlocking {
            c.settings.setOnboardingDone(true)
            c.settings.setFlashWarningShown()
            val profile = c.alarms.ensureDefaultProfile(app.getString(R.string.default_profile_name)).first().id
            c.alarms.save(AlarmEntity(hour = 7, minute = 0, daysMask = RepeatDays.WEEKDAYS, label = app.getString(R.string.label_hint).substringAfter(": "), profileId = profile, skipHolidays = true))
            c.alarms.save(AlarmEntity(hour = 9, minute = 30, daysMask = RepeatDays.WEEKEND, profileId = profile, challengeType = ChallengeType.QR, difficulty = Difficulty.HARD))
            c.alarms.save(AlarmEntity(hour = 6, minute = 15, profileId = profile, enabled = false, challengeType = ChallengeType.AUDIO))
            val random = Random(7)
            val today = LocalDate.now()
            for (daysAgo in 1..24) {
                val rang = today.minusDays(daysAgo.toLong()).atTime(7, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                c.stats.insert(
                    WakeRecordEntity(
                        alarmId = 1, scheduledAt = rang, rangAt = rang, solvedAt = rang + random.nextLong(35_000, 210_000),
                        wrongAttempts = random.nextInt(0, 3), maxEscalation = random.nextInt(0, 3), awakeCheckPassed = daysAgo != 13,
                        reRang = daysAgo == 13,
                    ),
                )
            }
        }
        val dir = "../fastlane/metadata/android/$locale/images/phoneScreenshots"
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        settle()
        activity.window.decorView.shot("$dir/1_alarms.png")

        show(activity) {
            val vm = AlarmEditorViewModel(c, 1, null, "")
            val ui by vm.ui.collectAsState()
            AlarmEditorScreen(vm, ui, onClose = {}, challengeSection = { ChallengeSection(vm, it) }, extraSections = { AwakeCheckSection(vm, it) })
        }
        activity.window.decorView.shot("$dir/2_editor.png")

        show(activity) {
            val alarm = AlarmEntity(id = 1, hour = 7, minute = 0, profileId = 1)
            val plan = ChallengePlan(listOf(ChallengeStep.MATH), Difficulty.MEDIUM, 3, PhotoStrictness.NORMAL)
            val session = RingingSession(AlarmIntents.Ring(1, 0, false, false, -1), alarm, -1, false, System.currentTimeMillis(), plan)
            RingingScreen(session, level = 2, headphones = false, flashing = false) {
                MathChallenge(MathSession(MathGenerator(Random(3)), Difficulty.MEDIUM, 3), onComplete = {})
            }
        }
        activity.window.decorView.shot("$dir/3_ringing.png")

        show(activity) { StatsScreen(StatsViewModel(c), onBack = {}) }
        activity.window.decorView.shot("$dir/4_stats.png")
    }

    private fun show(activity: MainActivity, content: @Composable () -> Unit) {
        activity.setContent { DespiertaYaTheme { Surface(Modifier.fillMaxSize()) { content() } } }
        settle()
    }

    /** Lets Room, DataStore and Compose finish: background threads plus main-looper frames. */
    private fun settle() = repeat(30) {
        Thread.sleep(50)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
    }

    private fun View.shot(path: String) = captureRoboImage(path)
}
