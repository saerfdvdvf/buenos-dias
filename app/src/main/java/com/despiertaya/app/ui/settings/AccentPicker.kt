package com.despiertaya.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.ui.components.AppIcon
import com.despiertaya.app.ui.theme.AccentColors
import com.despiertaya.app.ui.theme.AccentStore
import com.despiertaya.app.ui.theme.Background
import com.despiertaya.app.ui.theme.OnBackground

/** Names for TalkBack, in the same order as [AccentColors.PRESETS]. */
private val PRESET_NAMES = listOf(
    R.string.color_red, R.string.color_orange, R.string.color_amber, R.string.color_lime, R.string.color_green,
    R.string.color_teal, R.string.color_sky, R.string.color_blue, R.string.color_violet, R.string.color_pink,
    R.string.color_white,
)

/** Colour of the clock digits and highlights: presets plus any hue, always kept readable. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccentPicker() {
    val context = LocalContext.current
    val flow = remember { AccentStore.flow(context) }
    val current by flow.collectAsState()
    val accent = Color(current)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Live preview with the same style as the alarm list.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("07:00", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Medium, color = accent)
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(accent).padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.accent_preview_button), color = Background, style = MaterialTheme.typography.labelLarge)
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentColors.PRESETS.forEachIndexed { index, preset ->
                Swatch(Color(preset), stringResource(PRESET_NAMES[index]), selected = preset == current) {
                    AccentStore.set(context, preset)
                }
            }
        }

        Text(stringResource(R.string.accent_custom), style = MaterialTheme.typography.titleMedium)
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.horizontalGradient((0..360 step 30).map { Color(AccentColors.fromHue(it.toFloat())) })),
        )
        val hueLabel = stringResource(R.string.accent_hue)
        Slider(
            value = AccentColors.hue(current),
            onValueChange = { AccentStore.set(context, AccentColors.fromHue(it)) },
            valueRange = 0f..359f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.semantics { contentDescription = hueLabel },
        )
        Text(
            stringResource(R.string.accent_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Swatch(color: Color, name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .then(if (selected) Modifier.border(3.dp, OnBackground, CircleShape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) AppIcon(R.drawable.ic_check, null, Modifier.size(22.dp), tint = Background)
    }
}
