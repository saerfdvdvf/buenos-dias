package com.despiertaya.app.ui.legal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.despiertaya.app.R
import com.despiertaya.app.ui.components.AppTopBar
import com.despiertaya.app.ui.components.Section

/** Plain-language privacy notice (GDPR, ePrivacy, CCPA/CPRA, COPPA). Mirrors PRIVACY.md. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Scaffold(topBar = { AppTopBar(stringResource(R.string.privacy_title), onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.privacy_summary), style = MaterialTheme.typography.titleMedium)
            PrivacySection(R.string.privacy_collected_title, R.string.privacy_collected_text)
            PrivacySection(R.string.privacy_stored_title, R.string.privacy_stored_text)
            PrivacySection(R.string.privacy_files_title, R.string.privacy_files_text)
            PrivacySection(R.string.privacy_permissions_title, R.string.privacy_permissions_text)
            PrivacySection(R.string.privacy_delete_title, R.string.privacy_delete_text)
            PrivacySection(R.string.privacy_laws_title, R.string.privacy_laws_text)
        }
    }
}

@Composable
private fun PrivacySection(@StringRes title: Int, @StringRes text: Int) {
    Section(stringResource(title)) {
        Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
    }
}
