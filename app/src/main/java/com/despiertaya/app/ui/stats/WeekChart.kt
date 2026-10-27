package com.despiertaya.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.stats.DayValue
import com.despiertaya.app.ui.Formatters

/** Bar chart of the average time to wake for the last 7 days, drawn with Canvas. */
@Composable
fun WeekChart(week: List<DayValue>) {
    val context = LocalContext.current
    val barColor = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val max = (week.mapNotNull { it.averageSeconds }.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val description = week.joinToString(". ") { day ->
        val value = day.averageSeconds?.let { Formatters.seconds(context, it) } ?: context.getString(R.string.stats_no_alarm)
        "${Formatters.fullDay(day.date.dayOfWeek)}: $value"
    }
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(160.dp)) {
            val slot = size.width / week.size
            val barWidth = slot * 0.55f
            week.forEachIndexed { i, day ->
                val x = i * slot + (slot - barWidth) / 2
                val seconds = day.averageSeconds
                if (seconds == null) {
                    drawRoundRect(emptyColor, Offset(x, size.height - 6.dp.toPx()), Size(barWidth, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
                } else {
                    val h = (seconds.toFloat() / max) * (size.height - 8.dp.toPx()) + 6.dp.toPx()
                    drawRoundRect(barColor, Offset(x, size.height - h), Size(barWidth, h), CornerRadius(8.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            week.forEach { day ->
                Text(
                    Formatters.shortDay(day.date.dayOfWeek),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
