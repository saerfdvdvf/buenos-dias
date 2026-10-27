package com.despiertaya.app.ui.summary

import android.content.Context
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.despiertaya.app.R
import com.despiertaya.app.alarm.AlarmIntents
import com.despiertaya.app.alarm.AlarmIntents.putRing
import com.despiertaya.app.alarm.AlarmIntents.readRing
import com.despiertaya.app.container
import com.despiertaya.app.data.toSessions
import com.despiertaya.app.stats.StreakCalculator
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.alarms.HarderBadge
import com.despiertaya.app.ui.theme.DespiertaYaTheme
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

private data class SummaryData(
    val isTest: Boolean,
    val secondsToSolve: Long?,
    val wrongAttempts: Int,
    val streak: Int,
    val nextAlarm: ZonedDateTime?,
    val harderNext: Boolean,
)

/** Wake-up summary shown once the awake check passes. Offline: no weather, no internet. */
class SummaryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) setShowWhenLocked(true) else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        enableEdgeToEdge()
        val ring = intent.readRing()
        setContent {
            DespiertaYaTheme {
                Surface(Modifier.fillMaxSize()) {
                    val data by produceState<SummaryData?>(null) { value = load(this@SummaryActivity, ring) }
                    Summary(data, onClose = ::finish)
                }
            }
        }
    }

    private suspend fun load(context: Context, ring: AlarmIntents.Ring): SummaryData {
        val c = context.container
        var record = if (ring.isTest) null else c.stats.get(ring.recordId)
        // The service stores the solve time asynchronously; give it a moment.
        repeat(RETRIES) {
            if (ring.isTest || record?.solvedAt != null) return@repeat
            delay(RETRY_MS)
            record = c.stats.get(ring.recordId)
        }
        val sessions = c.stats.all().toSessions()
        val solved = record
        return SummaryData(
            isTest = ring.isTest,
            secondsToSolve = solved?.solvedAt?.let { (it - solved.rangAt) / 1000 },
            wrongAttempts = solved?.wrongAttempts ?: 0,
            streak = StreakCalculator.current(sessions),
            nextAlarm = c.scheduler.soonest(),
            harderNext = c.settings.current().punishmentPending,
        )
    }

    companion object {
        private const val RETRIES = 6
        private const val RETRY_MS = 300L

        fun start(context: Context, ring: AlarmIntents.Ring) {
            context.startActivity(
                Intent(context, SummaryActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putRing(ring),
            )
        }
    }
}

@Composable
private fun Summary(data: SummaryData?, onClose: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.summary_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        val now = LocalTime.now()
        BasicText(
            Formatters.time(context, now.hour, now.minute),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.displayLarge.copy(color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 96.sp),
        )
        Text(Formatters.date(LocalDate.now()), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (data != null) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (data.isTest) Text(stringResource(R.string.summary_test), style = MaterialTheme.typography.bodyLarge)
                    data.secondsToSolve?.let {
                        SummaryRow(stringResource(R.string.summary_time_to_solve), Formatters.seconds(context, it))
                    }
                    if (!data.isTest) SummaryRow(stringResource(R.string.summary_wrong), data.wrongAttempts.toString())
                    SummaryRow(stringResource(R.string.summary_streak), pluralStringResource(R.plurals.streak_days, data.streak, data.streak))
                    SummaryRow(
                        stringResource(R.string.summary_next_alarm),
                        data.nextAlarm?.let { "${Formatters.date(it.toLocalDate())} · ${Formatters.time(context, it.hour, it.minute)}" }
                            ?: stringResource(R.string.summary_no_next),
                    )
                    if (data.harderNext) HarderBadge()
                }
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp), shape = RoundedCornerShape(28.dp)) {
            Text(stringResource(R.string.action_close), style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}
