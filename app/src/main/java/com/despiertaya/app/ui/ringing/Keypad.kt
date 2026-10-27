package com.despiertaya.app.ui.ringing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.ui.components.AppIcon

/** Big numeric keypad designed to be hit half-asleep. */
@Composable
fun Keypad(onDigit: (Int) -> Unit, onDelete: () -> Unit, onSubmit: () -> Unit, submitEnabled: Boolean) {
    val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit -> DigitKey(digit, onDigit, Modifier.weight(1f)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val deleteLabel = stringResource(R.string.cd_delete_digit)
            FilledTonalButton(
                onClick = onDelete,
                modifier = Modifier.weight(1f).heightIn(min = 64.dp).semantics { contentDescription = deleteLabel },
                shape = RoundedCornerShape(18.dp),
            ) { AppIcon(R.drawable.ic_backspace, null) }
            DigitKey(0, onDigit, Modifier.weight(1f))
            val submitLabel = stringResource(R.string.cd_submit_answer)
            Button(
                onClick = onSubmit,
                enabled = submitEnabled,
                modifier = Modifier.weight(1f).heightIn(min = 64.dp).semantics { contentDescription = submitLabel },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) { AppIcon(R.drawable.ic_check, null) }
        }
    }
}

@Composable
private fun DigitKey(digit: Int, onDigit: (Int) -> Unit, modifier: Modifier) {
    FilledTonalButton(
        onClick = { onDigit(digit) },
        modifier = modifier.heightIn(min = 64.dp),
        shape = RoundedCornerShape(18.dp),
    ) { Text(digit.toString(), style = MaterialTheme.typography.headlineMedium) }
}
