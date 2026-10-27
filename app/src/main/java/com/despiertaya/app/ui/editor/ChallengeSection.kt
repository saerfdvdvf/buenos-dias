package com.despiertaya.app.ui.editor

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.despiertaya.app.R
import com.despiertaya.app.data.db.AlarmEntity
import com.despiertaya.app.ui.components.Section

/** Challenge choice for an alarm. */
@Composable
fun ChallengeSection(vm: AlarmEditorViewModel, draft: AlarmEntity) {
    Section(stringResource(R.string.section_challenge)) {
        Text(stringResource(R.string.challenge_math), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.challenge_math_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
