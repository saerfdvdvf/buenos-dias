package com.despiertaya.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.ui.components.SwitchRow

/** Photosensitivity warning shown once, before the first alarm can flash. */
@Composable
fun FlashWarningDialog(flashingEnabled: Boolean, onFlashingChange: (Boolean) -> Unit, onAcknowledge: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAcknowledge,
        title = { Text(stringResource(R.string.flash_warning_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.flash_warning_text))
                SwitchRow(stringResource(R.string.settings_flashing), flashingEnabled, onFlashingChange)
            }
        },
        confirmButton = { TextButton(onClick = onAcknowledge) { Text(stringResource(R.string.action_ok)) } },
    )
}
