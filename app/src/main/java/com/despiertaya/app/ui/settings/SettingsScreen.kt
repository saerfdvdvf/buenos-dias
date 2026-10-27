package com.despiertaya.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.R
import com.despiertaya.app.data.AppSettings
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.NavRow
import com.despiertaya.app.ui.components.Section
import com.despiertaya.app.ui.components.SwitchRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        c.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setFlashing(enabled: Boolean) = viewModelScope.launch { c.settings.setFlashingEnabled(enabled) }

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
    moreSections: @Composable () -> Unit = {},
) {
    val settings by vm.settings.collectAsState()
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
            Section(stringResource(R.string.settings_help)) {
                NavRow(R.drawable.ic_checkup, stringResource(R.string.checkup_title), stringResource(R.string.checkup_subtitle), onCheckup)
                NavRow(R.drawable.ic_info, stringResource(R.string.settings_tutorial), null, onTutorial)
            }
            moreSections()
        }
    }
}
