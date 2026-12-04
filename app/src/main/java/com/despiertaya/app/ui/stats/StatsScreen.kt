package com.despiertaya.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.data.db.WakeRecordEntity
import com.despiertaya.app.data.outcome
import com.despiertaya.app.stats.Outcome
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.Section
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: StatsViewModel, onBack: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current
    var confirmWipe by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val csvExporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            vm.exportCsv(context, uri) { ok ->
                scope.launch { snackbar.showSnackbar(context.getString(if (ok) R.string.export_done else R.string.export_failed)) }
            }
        }
    }
    val summary = ui.summary

    Scaffold(topBar = { AppTopBar(stringResource(R.string.stats_title), onBack) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val none = stringResource(R.string.stats_none)
                StatTile(stringResource(R.string.stats_average), summary?.averageSeconds?.let { Formatters.seconds(context, it) } ?: none)
                StatTile(stringResource(R.string.stats_current_streak), ui.currentStreak.toString())
                StatTile(stringResource(R.string.stats_best_streak), ui.bestStreak.toString())
                StatTile(
                    stringResource(R.string.stats_best_day),
                    summary?.bestDay?.let { "${Formatters.date(it.date)}\n${Formatters.seconds(context, it.secondsToWake)}" } ?: none,
                )
                StatTile(
                    stringResource(R.string.stats_worst_day),
                    summary?.worstDay?.let { "${Formatters.date(it.date)}\n${Formatters.seconds(context, it.secondsToWake)}" } ?: none,
                )
            }
            if (summary != null) {
                Section(stringResource(R.string.stats_week)) { WeekChart(summary.week) }
            }
            Section(stringResource(R.string.stats_month)) { MonthHeatmap(ui.daily) }
            Section(stringResource(R.string.stats_recent)) {
                if (ui.recent.isEmpty()) {
                    Text(stringResource(R.string.stats_empty), style = MaterialTheme.typography.bodyLarge)
                }
                ui.recent.forEach { RecordRow(it) }
            }
            OutlinedButton(
                onClick = { csvExporter.launch("buenos-dias-estadisticas.csv") },
                enabled = ui.csvRows.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.stats_export_csv)) }
            OutlinedButton(onClick = { confirmWipe = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.stats_wipe))
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text(stringResource(R.string.stats_wipe_title)) },
            text = { Text(stringResource(R.string.stats_wipe_text)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.wipe()
                    confirmWipe = false
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun StatTile(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.widthIn(min = 150.dp).semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun RecordRow(r: WakeRecordEntity) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val scheduled = Instant.ofEpochMilli(r.scheduledAt).atZone(zone)
    val rang = Instant.ofEpochMilli(r.rangAt).atZone(zone)
    val toSolve = r.solvedAt?.let { Formatters.seconds(context, (it - r.rangAt) / 1000) } ?: stringResource(R.string.stats_not_solved)
    val awake = stringResource(
        when (r.outcome()) {
            Outcome.FIRST_TRY -> R.string.stats_awake_passed
            Outcome.FAILED -> R.string.stats_awake_failed
            Outcome.PENDING -> R.string.stats_awake_pending
        },
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {
        Text(
            stringResource(
                R.string.stats_record_title,
                Formatters.date(scheduled.toLocalDate()),
                Formatters.time(context, scheduled.hour, scheduled.minute),
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(
                R.string.stats_record_detail,
                Formatters.time(context, rang.hour, rang.minute),
                toSolve,
                r.wrongAttempts,
                r.maxEscalation,
                awake,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
