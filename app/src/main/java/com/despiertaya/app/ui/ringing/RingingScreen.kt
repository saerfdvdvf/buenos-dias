package com.despiertaya.app.ui.ringing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.despiertaya.app.R
import com.despiertaya.app.alarm.Escalation
import com.despiertaya.app.alarm.RingingSession
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.components.AppIcon
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/** The ringing panel is always this dark, whatever the flashing background does. */
private val PanelColor = Color(0xFF111113)

@Composable
fun RingingScreen(
    session: RingingSession,
    level: Int,
    headphones: Boolean,
    flashing: Boolean,
    challenge: @Composable () -> Unit,
) {
    FlashingBackground(enabled = flashing, hz = Escalation.flashHz(level)) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = RoundedCornerShape(28.dp), color = PanelColor, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Clock()
                    StatusRow(session, level)
                    if (headphones) Notice(stringResource(R.string.headphones_notice), R.drawable.ic_headphones)
                    if (session.punished) Notice(stringResource(R.string.punished_notice), R.drawable.ic_bolt)
                }
            }
            Surface(shape = RoundedCornerShape(28.dp), color = PanelColor, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) { challenge() }
            }
        }
    }
}

@Composable
private fun Clock() {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1_000)
        }
    }
    BasicText(
        Formatters.time(context, now.hour, now.minute),
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        style = MaterialTheme.typography.displayLarge.copy(color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 48.sp, maxFontSize = 112.sp),
    )
    Text(
        Formatters.date(LocalDate.now()),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StatusRow(session: RingingSession, level: Int) {
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (session.ring.isTest) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(
                    stringResource(R.string.ringing_test_badge),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (session.alarm.escalationEnabled) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(R.drawable.ic_bolt, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.escalation_level, level, Escalation.MAX_LEVEL),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
    if (session.alarm.label.isNotBlank()) {
        Text(session.alarm.label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Notice(text: String, icon: Int) {
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppIcon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
