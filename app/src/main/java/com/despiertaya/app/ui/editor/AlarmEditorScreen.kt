package com.despiertaya.app.ui.editor

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.despiertaya.app.R
import com.despiertaya.app.alarm.RepeatDays
import com.despiertaya.app.alarm.sound.AlarmSound
import com.despiertaya.app.alarm.sound.SoundPreview
import com.despiertaya.app.challenge.math.Difficulty
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.Section
import com.despiertaya.app.ui.components.Stepper
import com.despiertaya.app.ui.components.SwitchRow
import com.despiertaya.app.ui.labelRes
import kotlinx.coroutines.launch
import java.time.DayOfWeek

/**
 * Alarm editor split into clear sections. [extraSections] lets later features (photo reference,
 * awake check) add their own blocks without growing this file.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorScreen(
    vm: AlarmEditorViewModel,
    ui: EditorUi,
    onClose: () -> Unit,
    challengeSection: @Composable (AlarmEntity) -> Unit,
    extraSections: @Composable (AlarmEntity) -> Unit = {},
) {
    val draft = ui.draft ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showTimePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val testMessage = stringResource(R.string.test_scheduled)

    Scaffold(
        topBar = {
            AppTopBar(
                stringResource(if (ui.isNew) R.string.editor_new_title else R.string.editor_edit_title),
                onBack = onClose,
            ) {
                if (!ui.isNew) {
                    IconButton(onClick = { confirmDelete = true }) {
                        AppIcon(R.drawable.ic_delete, stringResource(R.string.action_delete))
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.saveAndTest()
                            scope.launch { snackbar.showSnackbar(testMessage) }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) {
                        AppIcon(R.drawable.ic_test, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_test))
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                vm.save()
                                onClose()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.action_save)) }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Section(stringResource(R.string.section_time)) {
                val timeText = Formatters.time(context, draft.hour, draft.minute)
                val changeTime = stringResource(R.string.cd_change_time, timeText)
                Surface(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = changeTime },
                ) {
                    BasicText(
                        timeText,
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 20.dp),
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 36.sp, maxFontSize = 80.sp),
                    )
                }
            }

            Section(stringResource(R.string.section_days)) {
                DaysPicker(draft.daysMask) { mask -> vm.update { it.copy(daysMask = mask) } }
            }

            Section(stringResource(R.string.section_label)) {
                OutlinedTextField(
                    value = draft.label,
                    onValueChange = { text -> vm.update { it.copy(label = text.take(60)) } },
                    placeholder = { Text(stringResource(R.string.label_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Section(stringResource(R.string.section_profile)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ui.profiles.forEach { profile ->
                        FilterChip(
                            selected = draft.profileId == profile.id,
                            onClick = { vm.update { it.copy(profileId = profile.id) } },
                            label = { Text(profile.name) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            challengeSection(draft)

            Section(stringResource(R.string.section_difficulty)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { d ->
                        FilterChip(
                            selected = draft.difficulty == d,
                            onClick = { vm.update { it.copy(difficulty = d) } },
                            label = { Text(stringResource(d.labelRes())) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Stepper(
                    label = stringResource(R.string.math_operations, draft.mathOperations),
                    value = draft.mathOperations,
                    range = AlarmEditorViewModel.MIN_OPERATIONS..AlarmEditorViewModel.MAX_OPERATIONS,
                    onChange = { n -> vm.update { it.copy(mathOperations = n) } },
                )
            }

            SoundSection(vm, draft)

            Section(stringResource(R.string.section_escalation)) {
                SwitchRow(
                    title = stringResource(R.string.escalation_title),
                    subtitle = stringResource(R.string.escalation_subtitle),
                    checked = draft.escalationEnabled,
                    onChange = { on -> vm.update { it.copy(escalationEnabled = on) } },
                )
            }

            Section(stringResource(R.string.section_holidays)) {
                SwitchRow(
                    title = stringResource(R.string.holidays_title),
                    subtitle = stringResource(R.string.holidays_subtitle),
                    checked = draft.skipHolidays,
                    onChange = { on -> vm.update { it.copy(skipHolidays = on) } },
                )
            }

            extraSections(draft)
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showTimePicker) {
        val state = rememberTimePickerState(draft.hour, draft.minute, DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    vm.update { it.copy(hour = state.hour, minute = state.minute) }
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) } },
            text = { TimePicker(state = state) },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_alarm_title)) },
            text = { Text(stringResource(R.string.delete_alarm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.delete(onClose)
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaysPicker(mask: Int, onChange: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DayOfWeek.entries.forEach { day ->
            val selected = mask and RepeatDays.bit(day) != 0
            val fullName = Formatters.fullDay(day)
            Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = fullName }
                    .toggleable(value = selected, role = Role.Checkbox) { onChange(mask xor RepeatDays.bit(day)) },
            ) {
                Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Formatters.shortDay(day).take(2), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            0 to R.string.days_once,
            RepeatDays.WEEKDAYS to R.string.days_weekdays,
            RepeatDays.WEEKEND to R.string.days_weekend,
            RepeatDays.EVERY_DAY to R.string.days_every,
        ).forEach { (preset, label) ->
            FilterChip(
                selected = mask == preset,
                onClick = { onChange(preset) },
                label = { Text(stringResource(label)) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
private fun SoundSection(vm: AlarmEditorViewModel, draft: AlarmEntity) {
    val context = LocalContext.current
    val preview = remember { SoundPreview(context) }
    DisposableEffect(Unit) { onDispose { preview.stop() } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.setCustomSound(context.contentResolver, uri)
    }
    Section(stringResource(R.string.section_sound)) {
        listOf(
            AlarmSound.SIREN to R.string.sound_siren,
            AlarmSound.BEEP to R.string.sound_beep,
            AlarmSound.SCREECH to R.string.sound_screech,
        ).forEach { (sound, label) ->
            SoundRow(
                title = stringResource(label),
                selected = draft.sound == sound,
                onSelect = { vm.update { it.copy(sound = sound) } },
                onPreview = { preview.play(sound, null) },
            )
        }
        val customName = draft.customSoundName ?: stringResource(R.string.sound_custom_none)
        SoundRow(
            title = stringResource(R.string.sound_custom, customName),
            selected = draft.sound == AlarmSound.CUSTOM,
            onSelect = {
                if (draft.customSoundUri == null) picker.launch(arrayOf("audio/*"))
                else vm.update { it.copy(sound = AlarmSound.CUSTOM) }
            },
            onPreview = if (draft.customSoundUri != null) {
                { preview.play(AlarmSound.CUSTOM, draft.customSoundUri) }
            } else {
                null
            },
        )
        OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }, modifier = Modifier.heightIn(min = 48.dp)) {
            AppIcon(R.drawable.ic_music, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.sound_pick_file))
        }
        Text(
            stringResource(R.string.sound_alarm_stream_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SoundRow(title: String, selected: Boolean, onSelect: () -> Unit, onPreview: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = null)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge)
        }
        if (onPreview != null) {
            IconButton(onClick = onPreview) {
                AppIcon(R.drawable.ic_play, stringResource(R.string.cd_preview_sound, title))
            }
        }
    }
}
