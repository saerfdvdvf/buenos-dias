package com.despiertaya.app.ui.checkup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.despiertaya.app.R
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.theme.Success

/** Permission statuses, refreshed every time the screen comes back from a system settings page. */
@Composable
fun rememberPermissionStatuses(): List<PermissionStatus> {
    val context = LocalContext.current
    var statuses by remember { mutableStateOf(Permissions.statuses(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { statuses = Permissions.statuses(context) }
    return statuses
}

/** One permission with a green/red state, why it is needed and a button to fix it. */
@Composable
fun PermissionRow(status: PermissionStatus, onChanged: () -> Unit = {}) {
    val context = LocalContext.current
    var asked by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        asked = true
        onChanged()
    }
    val kind = status.kind
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                val color = when {
                    status.granted -> Success
                    kind.optional -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.primary
                }
                Box(Modifier.size(28.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                    AppIcon(if (status.granted) R.drawable.ic_check else R.drawable.ic_close, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.background)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(kind.title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(
                            when {
                                status.granted -> R.string.perm_state_ok
                                kind.optional -> R.string.perm_state_optional
                                else -> R.string.perm_state_missing
                            },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                    )
                }
            }
            Text(stringResource(kind.explanation), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!status.granted) {
                OutlinedButton(
                    onClick = {
                        val runtime = Permissions.runtimePermission(kind)
                        if (runtime != null && !asked) request.launch(runtime) else Permissions.openSettings(context, kind)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.perm_fix)) }
            }
        }
    }
}
