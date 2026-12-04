package com.despiertaya.app.ui.ringing

import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.alarm.DirectBootStore
import com.despiertaya.app.alarm.RingingController
import com.despiertaya.app.alarm.RingingService
import com.despiertaya.app.alarm.RingingSession
import com.despiertaya.app.challenge.ChallengeRules
import com.despiertaya.app.challenge.ChallengeStep
import com.despiertaya.app.container
import com.despiertaya.app.data.AppSettings
import com.despiertaya.app.ui.summary.SummaryActivity
import com.despiertaya.app.ui.theme.DespiertaYaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf

/**
 * Full-screen ringing screen shown over the lock screen. Back does nothing; leaving it does not
 * stop the alarm (the service keeps ringing and brings it back). It is not a way to block the
 * phone: power off, emergency calls and other apps keep working.
 */
class RingingActivity : ComponentActivity() {

    private val vm: RingingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
        val reduceMotion = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

        setContent {
            DespiertaYaTheme {
                val session by RingingController.session.collectAsState()
                val level by RingingController.level.collectAsState()
                val headphones by RingingController.headphones.collectAsState()
                // Before the first unlock after a reboot the settings file is not readable yet.
                val settingsFlow = remember {
                    if (DirectBootStore.isUnlocked(this@RingingActivity)) container.settings.settings else flowOf(AppSettings())
                }
                val settings by settingsFlow.collectAsState(initial = AppSettings())
                var seen by remember { mutableStateOf(false) }
                var solvedAt by remember { mutableStateOf(-1L) }

                // Finish when the alarm stops; wait briefly if we were opened before the service was ready.
                LaunchedEffect(session) {
                    if (session != null) {
                        seen = true
                    } else {
                        if (!seen) delay(STARTUP_GRACE_MS)
                        if (RingingController.session.value == null) finish()
                    }
                }

                val current = session
                val solved = current != null && solvedAt == current.startedAt
                if (current == null || solved) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(if (solved) R.string.ringing_done else R.string.ringing_starting),
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                } else {
                    RingingScreen(
                        session = current,
                        level = level,
                        headphones = headphones,
                        flashing = settings.flashingEnabled && !reduceMotion,
                    ) {
                        ChallengeSteps(vm, current) {
                            solvedAt = current.startedAt
                            RingingService.solved(this@RingingActivity, vm.wrongAttempts)
                            // Without an awake check the summary comes right away.
                            if (!current.alarm.awakeCheckEnabled) SummaryActivity.start(this@RingingActivity, current.ring)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        RingingController.screenVisible = true
    }

    override fun onPause() {
        RingingController.screenVisible = false
        super.onPause()
    }

    @Composable
    private fun ChallengeSteps(vm: RingingViewModel, session: RingingSession, onAllDone: () -> Unit) {
        vm.bind(session)
        val index = vm.stepIndex
        val revision = vm.revision
        val advance = { if (vm.completeStep()) onAllDone() }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (vm.stepCount > 1) {
                Text(
                    stringResource(R.string.step_progress, (index + 1).coerceAtMost(vm.stepCount), vm.stepCount),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            key(index, revision) {
                when (vm.currentStep) {
                    ChallengeStep.MATH -> MathChallenge(vm.mathForCurrentStep(), onComplete = advance)
                    ChallengeStep.PHOTO -> {
                        val reference = vm.reference
                        if (reference == null) {
                            Text(stringResource(R.string.photo_loading), style = MaterialTheme.typography.bodyLarge)
                        } else {
                            PhotoChallenge(
                                reference = reference,
                                strictness = session.plan.photoStrictness,
                                canEscape = ChallengeRules.canEscapePhoto(vm.photoFailures),
                                onFailedAttempt = vm::photoFailed,
                                onSuccess = advance,
                                onCameraUnavailable = vm::photoUnavailable,
                                onEscape = vm::escapeCamera,
                            )
                        }
                    }
                    ChallengeStep.QR -> {
                        val code = vm.qrCode
                        if (code == null) {
                            LaunchedEffect(Unit) { vm.qrUnavailable() }
                        } else {
                            QrChallenge(
                                registered = code,
                                canEscape = ChallengeRules.canEscapePhoto(vm.photoFailures),
                                onWrongCode = vm::photoFailed,
                                onSuccess = advance,
                                onCameraUnavailable = vm::qrUnavailable,
                                onEscape = vm::escapeCamera,
                            )
                        }
                    }
                    ChallengeStep.AUDIO -> AudioChallenge(vm.audioForCurrentStep(), onComplete = advance, onUnavailable = vm::audioUnavailable)
                    null -> Unit
                }
            }
        }
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private companion object {
        const val STARTUP_GRACE_MS = 4_000L
    }
}
