package com.despiertaya.app.ui.alarms

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.despiertaya.app.R
import com.despiertaya.app.challenge.ChallengeType
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.data.db.ProfileEntity
import com.despiertaya.app.ui.Formatters
import com.despiertaya.app.ui.components.AppChip
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.SwitchRow
import com.despiertaya.app.ui.labelRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    ui: AlarmListUi,
    onFilter: (Long?) -> Unit,
    onToggle: (AlarmEntity, Boolean) -> Unit,
    onDelete: (AlarmEntity) -> Unit,
    onProfileToggle: (ProfileEntity, Boolean) -> Unit,
    onOpen: (Long) -> Unit,
    onCreate: () -> Unit,
    onManageProfiles: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onQuickTest: () -> Unit,
    header: @Composable () -> Unit = {},
) {
    var pendingDelete by remember { mutableStateOf<AlarmEntity?>(null) }

    Scaffold(
        topBar = {
            AppTopBar(stringResource(R.string.app_name), onBack = null, titleContent = { BrandTitle() }) {
                IconButton(onClick = onQuickTest) { AppIcon(R.drawable.ic_test, stringResource(R.string.cd_quick_test)) }
                IconButton(onClick = onStats) { AppIcon(R.drawable.ic_stats, stringResource(R.string.cd_stats)) }
                IconButton(onClick = onSettings) { AppIcon(R.drawable.ic_settings, stringResource(R.string.cd_settings)) }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreate,
                modifier = Modifier.size(72.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { AppIcon(R.drawable.ic_add, stringResource(R.string.cd_new_alarm), Modifier.size(32.dp)) }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { header() }
            item {
                ProfileChips(ui.profiles, ui.filter, onFilter, onManageProfiles)
            }
            val selected = ui.profiles.firstOrNull { it.id == ui.filter }
            if (selected != null) {
                item {
                    ProfileToggleRow(selected, onProfileToggle)
                }
            }
            if (!ui.loading && ui.cards.isEmpty()) {
                item { EmptyState() }
            }
            items(ui.cards, key = { it.alarm.id }) { card ->
                SwipeToDeleteCard(card, ui.nowMillis, onToggle, { pendingDelete = it }, onOpen)
            }
        }
    }

    pendingDelete?.let { alarm ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_alarm_title)) },
            text = { Text(stringResource(R.string.delete_alarm_text)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(alarm)
                    pendingDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun ProfileChips(profiles: List<ProfileEntity>, filter: Long?, onFilter: (Long?) -> Unit, onManage: () -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            AppChip(selected = filter == null, onClick = { onFilter(null) }, label = stringResource(R.string.filter_all))
        }
        items(profiles, key = { it.id }) { profile ->
            val label = if (profile.enabled) profile.name else stringResource(R.string.profile_off_suffix, profile.name)
            AppChip(selected = filter == profile.id, onClick = { onFilter(profile.id) }, label = label)
        }
        item {
            FilterChip(
                selected = false,
                onClick = onManage,
                label = { Text(stringResource(R.string.profiles_manage)) },
                leadingIcon = { AppIcon(R.drawable.ic_edit, null, Modifier.size(18.dp)) },
                modifier = Modifier.height(48.dp),
            )
        }
    }
}

@Composable
private fun ProfileToggleRow(profile: ProfileEntity, onToggle: (ProfileEntity, Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        SwitchRow(
            title = stringResource(R.string.profile_toggle_title, profile.name),
            subtitle = stringResource(R.string.profile_toggle_subtitle),
            checked = profile.enabled,
            onChange = { onToggle(profile, it) },
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(R.drawable.ic_bolt, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.empty_text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteCard(
    card: AlarmCardUi,
    now: Long,
    onToggle: (AlarmEntity, Boolean) -> Unit,
    onAskDelete: (AlarmEntity) -> Unit,
    onOpen: (Long) -> Unit,
) {
    val state = rememberSwipeToDismissBoxState()
    // Swiping only asks for confirmation; the card snaps back until the user confirms.
    LaunchedEffect(state.currentValue) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) {
            onAskDelete(card.alarm)
            state.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { AppIcon(R.drawable.ic_delete, null, tint = MaterialTheme.colorScheme.primary) }
        },
    ) {
        AlarmCard(card, now, onToggle, onAskDelete, onOpen)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlarmCard(
    card: AlarmCardUi,
    now: Long,
    onToggle: (AlarmEntity, Boolean) -> Unit,
    onAskDelete: (AlarmEntity) -> Unit,
    onOpen: (Long) -> Unit,
) {
    val context = LocalContext.current
    val alarm = card.alarm
    val deleteLabel = stringResource(R.string.action_delete)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onOpen(alarm.id) },
                onLongClick = { onAskDelete(alarm) },
                onLongClickLabel = deleteLabel,
            )
            .semantics {
                customActions = listOf(CustomAccessibilityAction(deleteLabel) { onAskDelete(alarm); true })
            },
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).alpha(if (card.active) 1f else INACTIVE_ALPHA)) {
                BasicText(
                    text = Formatters.time(context, alarm.hour, alarm.minute),
                    // The time is drawn in the user's accent colour (Settings → Appearance).
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = if (card.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 64.sp),
                )
                Text(
                    Formatters.days(context, alarm.daysMask),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (alarm.label.isNotBlank()) {
                    Text(alarm.label, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ChallengeIcons(alarm.challengeType)
                    Spacer(Modifier.width(12.dp))
                    AppIcon(R.drawable.ic_profile, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.card_profile, card.profileName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                NextRingText(card, now)
                if (card.harderBadge) {
                    Spacer(Modifier.height(8.dp))
                    HarderBadge()
                }
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = alarm.enabled,
                onCheckedChange = { onToggle(alarm, it) },
                modifier = Modifier.semantics {
                    contentDescription = context.getString(R.string.cd_alarm_switch, Formatters.time(context, alarm.hour, alarm.minute))
                },
            )
        }
    }
}

@Composable
private fun NextRingText(card: AlarmCardUi, now: Long) {
    val context = LocalContext.current
    val next = card.next ?: return
    Spacer(Modifier.height(6.dp))
    val untilMs = next.at.toInstant().toEpochMilli() - now
    Text(
        stringResource(R.string.card_rings_in, Formatters.duration(context, untilMs)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    next.skippedHoliday?.let {
        Text(
            stringResource(R.string.card_skipped_holiday, Formatters.date(it)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun HarderBadge() {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_bolt, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.badge_harder),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun ChallengeIcons(type: ChallengeType) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val description = stringResource(type.labelRes())
    val icons = when (type) {
        ChallengeType.MATH -> listOf(R.drawable.ic_math)
        ChallengeType.PHOTO -> listOf(R.drawable.ic_camera)
        ChallengeType.BOTH -> listOf(R.drawable.ic_math, R.drawable.ic_camera)
        ChallengeType.QR -> listOf(R.drawable.ic_qr)
        ChallengeType.AUDIO -> listOf(R.drawable.ic_ear)
    }
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        icons.forEach { AppIcon(it, null, Modifier.size(18.dp), tint = tint) }
    }
}

/** Dimming for alarms that are off; keeps muted text above 4.5:1 contrast. */
private const val INACTIVE_ALPHA = 0.72f

/** "Open Clock" wordmark with the logo, "Clock" in the accent colour. */
@Composable
private fun BrandTitle() {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { heading() }) {
        AppIcon(R.drawable.ic_logo, null, Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(
            buildAnnotatedString {
                append("Open ")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("Clock") }
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}
