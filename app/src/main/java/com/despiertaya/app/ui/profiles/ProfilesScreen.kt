package com.despiertaya.app.ui.profiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.despiertaya.app.AppContainer
import com.despiertaya.app.R
import com.despiertaya.app.data.AlarmRepository
import com.despiertaya.app.data.db.ProfileEntity
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.components.AppTopBar
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfilesViewModel(private val c: AppContainer) : ViewModel() {
    val profiles: StateFlow<List<ProfileEntity>> =
        c.alarms.observeProfiles().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) c.alarms.addProfile(name)
    }

    fun rename(profile: ProfileEntity, name: String) = viewModelScope.launch {
        if (name.isNotBlank()) c.alarms.updateProfile(profile.copy(name = name))
    }

    fun setEnabled(profile: ProfileEntity, enabled: Boolean) = viewModelScope.launch {
        c.alarms.updateProfile(profile.copy(enabled = enabled))
        c.scheduler.rescheduleAll()
    }

    fun delete(profile: ProfileEntity) = viewModelScope.launch {
        if (c.alarms.allProfiles().size <= 1) return@launch
        // Cancel the alarms of this profile before the cascade removes them.
        c.alarms.allAlarms().filter { it.profileId == profile.id }.forEach {
            c.scheduler.cancel(it.id)
            c.photos.delete(it.referencePhoto)
        }
        c.alarms.deleteProfile(profile)
        c.scheduler.rescheduleAll()
    }
}

private sealed interface ProfileDialog {
    data object Add : ProfileDialog
    data class Rename(val profile: ProfileEntity) : ProfileDialog
    data class Delete(val profile: ProfileEntity) : ProfileDialog
}

@Composable
fun ProfilesScreen(vm: ProfilesViewModel, onBack: () -> Unit) {
    val profiles by vm.profiles.collectAsState()
    var dialog by remember { mutableStateOf<ProfileDialog?>(null) }

    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.profiles_title), onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialog = ProfileDialog.Add },
                icon = { AppIcon(R.drawable.ic_add, null) },
                text = { Text(stringResource(R.string.profiles_add)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.profiles_explain),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(profiles, key = { it.id }) { profile ->
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(if (profile.enabled) R.string.profile_on else R.string.profile_off),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val switchLabel = stringResource(R.string.cd_profile_switch, profile.name)
                        Switch(
                            checked = profile.enabled,
                            onCheckedChange = { vm.setEnabled(profile, it) },
                            modifier = Modifier.semantics { contentDescription = switchLabel },
                        )
                        IconButton(onClick = { dialog = ProfileDialog.Rename(profile) }) {
                            AppIcon(R.drawable.ic_edit, stringResource(R.string.cd_rename_profile, profile.name))
                        }
                        IconButton(onClick = { dialog = ProfileDialog.Delete(profile) }, enabled = profiles.size > 1) {
                            AppIcon(R.drawable.ic_delete, stringResource(R.string.cd_delete_profile, profile.name))
                        }
                    }
                }
            }
        }
    }

    when (val d = dialog) {
        ProfileDialog.Add -> NameDialog(stringResource(R.string.profiles_add), "", onDismiss = { dialog = null }) {
            vm.add(it)
            dialog = null
        }
        is ProfileDialog.Rename -> NameDialog(stringResource(R.string.profiles_rename), d.profile.name, onDismiss = { dialog = null }) {
            vm.rename(d.profile, it)
            dialog = null
        }
        is ProfileDialog.Delete -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.profiles_delete_title, d.profile.name)) },
            text = { Text(stringResource(R.string.profiles_delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(d.profile)
                    dialog = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
        null -> Unit
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(AlarmRepository.MAX_NAME) },
                label = { Text(stringResource(R.string.profiles_name)) },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
