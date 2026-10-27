package com.despiertaya.app.ui.awake

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.despiertaya.app.R
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.AlarmIntents.readRing
import com.despiertaya.app.alarm.AlarmScheduler
import com.despiertaya.app.alarm.AwakeCheck
import com.despiertaya.app.ui.summary.SummaryActivity
import com.despiertaya.app.ui.theme.DespiertaYaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** "Still awake?" screen with a 60-second countdown and one huge button. */
class AwakeCheckActivity : ComponentActivity() {

    private var state by mutableStateOf(AwakeState.WAITING)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        enableEdgeToEdge()
        handle(intent)
        setContent {
            DespiertaYaTheme {
                Surface(Modifier.fillMaxSize()) {
                    AwakeContent(intent.getLongExtra(AlarmIntents.EXTRA_CHECK_AT, System.currentTimeMillis()))
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    /** The notification's "I'm awake" button opens this screen already confirmed. */
    private fun handle(intent: Intent) {
        if (intent.getBooleanExtra(AlarmIntents.EXTRA_CONFIRM, false)) confirm()
    }

    private fun confirm() {
        if (state != AwakeState.WAITING) return
        state = AwakeState.CONFIRMING
        lifecycleScope.launch {
            val ring = intent.readRing()
            if (AwakeCheck.confirm(this@AwakeCheckActivity, ring)) {
                state = AwakeState.CONFIRMED
                SummaryActivity.start(this@AwakeCheckActivity, ring)
                finish()
            } else {
                state = AwakeState.TOO_LATE
            }
        }
    }

    @Composable
    private fun AwakeContent(checkAt: Long) {
        val deadline = checkAt + AlarmScheduler.AWAKE_WINDOW_MS
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                now = System.currentTimeMillis()
                if (state == AwakeState.WAITING && now >= deadline) state = AwakeState.TOO_LATE
                delay(500)
            }
        }
        val secondsLeft = ((deadline - now) / 1000).coerceAtLeast(0)

        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state) {
                AwakeState.WAITING, AwakeState.CONFIRMING -> {
                    Text(
                        stringResource(R.string.awake_title),
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.awake_seconds_left, secondsLeft),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    Button(
                        onClick = ::confirm,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                        shape = RoundedCornerShape(32.dp),
                    ) { Text(stringResource(R.string.awake_button), style = MaterialTheme.typography.headlineMedium) }
                    Text(
                        stringResource(R.string.awake_explain),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                AwakeState.CONFIRMED -> AwakeDone(stringResource(R.string.awake_confirmed))
                AwakeState.TOO_LATE -> AwakeDone(stringResource(R.string.awake_too_late))
            }
        }
    }

    @Composable
    private fun AwakeDone(message: String) {
        Text(message, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Button(onClick = { finish() }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            Text(stringResource(R.string.action_close))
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
}

private enum class AwakeState { WAITING, CONFIRMING, CONFIRMED, TOO_LATE }
