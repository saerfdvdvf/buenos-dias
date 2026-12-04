package com.despiertaya.app.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.ui.checkup.PermissionRow
import com.despiertaya.app.ui.checkup.rememberPermissionStatuses
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.components.SwitchRow
import kotlinx.coroutines.launch

private const val PAGES = 4

/**
 * Four-step tutorial: what the app does, how it works, permissions one by one, and the safety
 * notes (flashing warning, hearing protection). It can be reopened from Settings.
 */
@Composable
fun OnboardingScreen(flashingEnabled: Boolean, onFlashingChange: (Boolean) -> Unit, onFinish: () -> Unit) {
    val pager = rememberPagerState { PAGES }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (page) {
                    0 -> InfoPage(R.drawable.ic_logo, R.string.onb1_title, R.string.onb1_text)
                    1 -> InfoPage(R.drawable.ic_math, R.string.onb2_title, R.string.onb2_text)
                    2 -> PermissionsPage()
                    else -> SafetyPage(flashingEnabled, onFlashingChange)
                }
            }
        }
        val pageLabel = stringResource(R.string.onb_page, pager.currentPage + 1, PAGES)
        Row(
            Modifier.fillMaxWidth().padding(16.dp).semantics { contentDescription = pageLabel },
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(PAGES) { i ->
                Box(
                    Modifier.padding(4.dp).size(10.dp).background(
                        if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        CircleShape,
                    ),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (pager.currentPage > 0) {
                OutlinedButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.onb_back)) }
            }
            Button(
                onClick = {
                    if (pager.currentPage == PAGES - 1) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            ) { Text(stringResource(if (pager.currentPage == PAGES - 1) R.string.onb_start else R.string.onb_next)) }
        }
    }
}

@Composable
private fun InfoPage(@DrawableRes icon: Int, @StringRes title: Int, @StringRes text: Int) {
    Spacer(Modifier.heightIn(min = 24.dp))
    // Branded badge: the icon in white on an accent gradient circle, like the launcher icon.
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(icon, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onPrimary)
    }
    Text(stringResource(title), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
    Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun PermissionsPage() {
    Text(stringResource(R.string.onb3_title), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
    Text(stringResource(R.string.onb3_text), style = MaterialTheme.typography.bodyLarge)
    rememberPermissionStatuses().forEach { PermissionRow(it) }
}

@Composable
private fun SafetyPage(flashingEnabled: Boolean, onFlashingChange: (Boolean) -> Unit) {
    Text(stringResource(R.string.onb4_title), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
    Row(verticalAlignment = Alignment.Top) {
        AppIcon(R.drawable.ic_info, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.flash_warning_text), style = MaterialTheme.typography.bodyLarge)
    }
    SwitchRow(
        title = stringResource(R.string.settings_flashing),
        subtitle = stringResource(R.string.settings_flashing_subtitle),
        checked = flashingEnabled,
        onChange = onFlashingChange,
    )
    Row(verticalAlignment = Alignment.Top) {
        AppIcon(R.drawable.ic_headphones, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.onb4_hearing), style = MaterialTheme.typography.bodyLarge)
    }
    Row(verticalAlignment = Alignment.Top) {
        AppIcon(R.drawable.ic_shield, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.onb4_privacy), style = MaterialTheme.typography.bodyLarge)
    }
}
