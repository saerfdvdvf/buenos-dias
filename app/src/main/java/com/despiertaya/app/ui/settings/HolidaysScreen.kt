package com.despiertaya.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.alarm.holiday.HolidayCalendar
import com.despiertaya.app.alarm.holiday.Region
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.Section
import com.despiertaya.app.ui.labelRes
import java.time.Instant
import java.time.MonthDay
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Region whose holidays are skipped, plus the user's own local holidays. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidaysScreen(vm: SettingsViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val current = runCatching { Region.valueOf(settings.region) }.getOrDefault(Region.NONE)
    val local = HolidayCalendar.parseLocal(settings.localHolidays).sortedWith(compareBy({ it.monthValue }, { it.dayOfMonth }))
    var choosingRegion by remember { mutableStateOf(false) }
    var addingDay by remember { mutableStateOf(false) }

    Scaffold(topBar = { AppTopBar(stringResource(R.string.holidays_settings_title), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.holidays_settings_intro), style = MaterialTheme.typography.bodyLarge)
            Section(stringResource(R.string.holidays_region_title)) {
                Text(stringResource(current.labelRes()), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { choosingRegion = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.holidays_region_change))
                }
                Text(
                    stringResource(R.string.holidays_region_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Section(stringResource(R.string.holidays_local_title)) {
                if (local.isEmpty()) Text(stringResource(R.string.holidays_local_none), style = MaterialTheme.typography.bodyLarge)
                local.forEach { day ->
                    val label = formatMonthDay(day)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.removeLocalHoliday(day) }) {
                            AppIcon(R.drawable.ic_delete, stringResource(R.string.cd_delete_holiday, label))
                        }
                    }
                }
                OutlinedButton(onClick = { addingDay = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.holidays_local_add))
                }
            }
        }
    }

    if (choosingRegion) {
        AlertDialog(
            onDismissRequest = { choosingRegion = false },
            title = { Text(stringResource(R.string.holidays_region_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Region.entries.forEach { region ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                selected = region == current,
                                role = Role.RadioButton,
                                onClick = {
                                    vm.setRegion(region)
                                    choosingRegion = false
                                },
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = region == current, onClick = null)
                            Text(stringResource(region.labelRes()), modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosingRegion = false }) { Text(stringResource(R.string.action_close)) } },
        )
    }

    if (addingDay) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { addingDay = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        vm.addLocalHoliday(MonthDay.from(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC)))
                    }
                    addingDay = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { addingDay = false }) { Text(stringResource(R.string.action_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

private fun formatMonthDay(day: MonthDay): String {
    val pattern = if (Locale.getDefault().language == "en") "MMMM d" else "d MMMM"
    return day.atYear(2000).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}
