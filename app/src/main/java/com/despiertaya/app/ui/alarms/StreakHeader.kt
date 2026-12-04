package com.despiertaya.app.ui.alarms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.despiertaya.app.R
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.components.AppIcon
import java.time.LocalDate

/**
 * Hero card at the top of the main screen: the next alarm in big accent digits, how long until it
 * rings, and the streak.
 */
@Composable
fun HomeHeader(ui: AlarmListUi) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val next = ui.cards.filter { it.active }.mapNotNull { it.next?.at }.minOrNull()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(
                Brush.linearGradient(listOf(accent.copy(alpha = 0.30f), MaterialTheme.colorScheme.surfaceContainer)),
            )
            .padding(24.dp)
            .semantics(mergeDescendants = true) {},
    ) {
        Text(
            stringResource(R.string.summary_next_alarm).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (next == null) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.summary_no_next), style = MaterialTheme.typography.headlineMedium)
        } else {
            val time = Formatters.time(context, next.hour, next.minute)
            val day = if (next.toLocalDate() == LocalDate.now()) "" else Formatters.fullDay(next.dayOfWeek)
            BasicText(
                time,
                style = MaterialTheme.typography.displayLarge.copy(color = accent, fontWeight = FontWeight.Medium),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 80.sp),
            )
            val untilMs = next.toInstant().toEpochMilli() - ui.nowMillis
            Text(
                listOf(day.replaceFirstChar { it.titlecase() }, stringResource(R.string.card_rings_in, Formatters.duration(context, untilMs)))
                    .filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(16.dp))
        StreakPill(ui.streak, ui.bestStreak)
    }
}

@Composable
private fun StreakPill(current: Int, best: Int) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            AppIcon(R.drawable.ic_flame, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                pluralStringResource(R.plurals.streak_days, current, current),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "· " + stringResource(R.string.stats_best_streak) + ": $best",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
