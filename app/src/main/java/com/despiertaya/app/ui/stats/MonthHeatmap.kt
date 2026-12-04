package com.despiertaya.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.stats.MonthCalendar
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.components.AppIcon
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Month calendar coloured by time to wake: darker red = took longer. Days without alarms stay grey.
 * Each day is announced by TalkBack with its value.
 */
@Composable
fun MonthHeatmap(daily: Map<LocalDate, Long>) {
    val context = LocalContext.current
    var month by remember { mutableStateOf(YearMonth.now()) }
    val max = (daily.filterKeys { YearMonth.from(it) == month }.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    val red = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                AppIcon(R.drawable.ic_back, stringResource(R.string.cd_previous_month))
            }
            Text(
                month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())).replaceFirstChar { it.titlecase() },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.now()) {
                AppIcon(R.drawable.ic_back, stringResource(R.string.cd_next_month), Modifier.rotate(180f))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach {
                Text(Formatters.shortDay(it).take(2), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
        }
        MonthCalendar.grid(month, daily).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { cell ->
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (cell != null) {
                            val seconds = cell.seconds
                            val label = "${Formatters.date(cell.date)}: " +
                                (seconds?.let { Formatters.seconds(context, it) } ?: context.getString(R.string.stats_no_alarm))
                            val alpha = if (seconds == null) 0f else 0.25f + 0.75f * seconds / max
                            val color = if (seconds == null) empty else red.copy(alpha = alpha)
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f).background(color, RoundedCornerShape(8.dp))
                                    .semantics { contentDescription = label },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    cell.date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    // Light text on pale cells, dark text on strong red, for contrast.
                                    color = if (alpha < 0.6f) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
