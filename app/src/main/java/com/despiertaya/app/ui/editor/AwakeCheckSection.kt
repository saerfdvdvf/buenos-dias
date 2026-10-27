package com.despiertaya.app.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.despiertaya.app.R
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.ui.components.Section
import com.despiertaya.app.ui.components.Stepper
import com.despiertaya.app.ui.components.SwitchRow

@Composable
fun AwakeCheckSection(vm: AlarmEditorViewModel, draft: AlarmEntity) {
    Section(stringResource(R.string.section_awake)) {
        SwitchRow(
            title = stringResource(R.string.awake_setting_title),
            subtitle = stringResource(R.string.awake_setting_subtitle),
            checked = draft.awakeCheckEnabled,
            onChange = { on -> vm.update { it.copy(awakeCheckEnabled = on) } },
        )
        if (draft.awakeCheckEnabled) {
            Stepper(
                label = stringResource(R.string.awake_delay, draft.awakeCheckDelayMinutes),
                value = draft.awakeCheckDelayMinutes,
                range = AlarmEditorViewModel.MIN_AWAKE_DELAY..AlarmEditorViewModel.MAX_AWAKE_DELAY,
                onChange = { m -> vm.update { it.copy(awakeCheckDelayMinutes = m) } },
            )
        }
    }
}
