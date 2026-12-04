package com.despiertaya.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.R
import com.despiertaya.app.alarm.holiday.HolidayCalendar
import com.despiertaya.app.alarm.holiday.Region
import com.despiertaya.app.data.AppSettings
import com.despiertaya.app.data.DataEraser
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.NavRow
import com.despiertaya.app.ui.components.Section
import com.despiertaya.app.ui.components.SwitchRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.MonthDay

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setFlashing(enabled: Boolean) = viewModelScope.launch { c.settings.setFlashingEnabled(enabled) }

    /** Deletes everything stored by the app, then runs [onDone] on the main thread. */
    fun eraseEverything(context: Context, onDone: () -> Unit) = viewModelScope.launch {
        DataEraser.eraseEverything(context.applicationContext)
        onDone()
    }

    fun setRegion(region: Region) = viewModelScope.launch {
        c.settings.setRegion(region)
        c.scheduler.rescheduleAll()
    }

    fun addLocalHoliday(day: MonthDay) = viewModelScope.launch {
        c.settings.setLocalHolidays(settings.value.localHolidays + HolidayCalendar.formatLocal(day))
        c.scheduler.rescheduleAll()
    }

    fun removeLocalHoliday(day: MonthDay) = viewModelScope.launch {
        c.settings.setLocalHolidays(settings.value.localHolidays - HolidayCalendar.formatLocal(day))
        c.scheduler.rescheduleAll()
    }

    fun acknowledgeFlashWarning() = viewModelScope.launch { c.settings.setFlashWarningShown() }

    fun finishOnboarding() = viewModelScope.launch {
        c.settings.setOnboardingDone(true)
        c.settings.setFlashWarningShown()
    }
}

@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    onCheckup: () -> Unit,
    onTutorial: () -> Unit,
    onPrivacy: () -> Unit,
    onHolidays: () -> Unit,
    onLicenses: () -> Unit,
    onErased: () -> Unit,
) {
    val settings by vm.settings.collectAsState()
    val context = LocalContext.current
    var confirmErase by remember { mutableStateOf(false) }
    Scaffold(topBar = { AppTopBar(stringResource(R.string.settings_title), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Section(stringResource(R.string.settings_ringing_screen)) {
                SwitchRow(
                    title = stringResource(R.string.settings_flashing),
                    subtitle = stringResource(R.string.settings_flashing_subtitle),
                    checked = settings.flashingEnabled,
                    onChange = vm::setFlashing,
                )
            }
            Section(stringResource(R.string.holidays_settings_title)) {
                NavRow(R.drawable.ic_calendar, stringResource(R.string.holidays_settings_title), stringResource(R.string.holidays_settings_subtitle), onHolidays)
            }
            Section(stringResource(R.string.settings_help)) {
                NavRow(R.drawable.ic_checkup, stringResource(R.string.checkup_title), stringResource(R.string.checkup_subtitle), onCheckup)
                NavRow(R.drawable.ic_info, stringResource(R.string.settings_tutorial), null, onTutorial)
            }
            Section(stringResource(R.string.settings_privacy_data)) {
                NavRow(R.drawable.ic_shield, stringResource(R.string.privacy_title), stringResource(R.string.privacy_row_subtitle), onPrivacy)
                NavRow(R.drawable.ic_doc, stringResource(R.string.licenses_title), null, onLicenses)
                NavRow(R.drawable.ic_delete, stringResource(R.string.erase_title), stringResource(R.string.erase_subtitle)) { confirmErase = true }
            }
        }
    }

    if (confirmErase) {
        AlertDialog(
            onDismissRequest = { confirmErase = false },
            title = { Text(stringResource(R.string.erase_confirm_title)) },
            text = { Text(stringResource(R.string.erase_confirm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmErase = false
                    vm.eraseEverything(context, onErased)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmErase = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
