package com.despiertaya.app.ui.ringing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.challenge.qr.CodeScanner
import com.despiertaya.app.ui.camera.CodeScanView
import kotlinx.coroutines.delay

/** Scan the registered code. After several wrong codes or a few minutes, harder math can replace it. */
@Composable
fun QrChallenge(
    registered: String,
    canEscape: Boolean,
    onWrongCode: () -> Unit,
    onSuccess: () -> Unit,
    onCameraUnavailable: () -> Unit,
    onEscape: () -> Unit,
) {
    var wrong by remember { mutableStateOf(false) }
    var waitedLong by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(ESCAPE_AFTER_MS)
        waitedLong = true
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.qr_instructions), style = MaterialTheme.typography.titleMedium)
        CodeScanView(
            onCode = { code ->
                if (CodeScanner.matches(registered, code)) {
                    onSuccess()
                } else {
                    wrong = true
                    onWrongCode()
                }
            },
            onError = onCameraUnavailable,
        )
        if (wrong) {
            Text(
                stringResource(R.string.qr_wrong_code),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        if (canEscape || waitedLong) {
            OutlinedButton(onClick = onEscape, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.photo_escape))
            }
        }
    }
}

private const val ESCAPE_AFTER_MS = 3 * 60 * 1000L
