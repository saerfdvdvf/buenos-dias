package com.despiertaya.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.despiertaya.app.ui.AppNavigation
import com.despiertaya.app.ui.theme.DespiertaYaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            container.alarms.ensureDefaultProfile(getString(R.string.default_profile_name))
            // Cheap and idempotent: guarantees alarms are scheduled even if a broadcast was missed.
            container.scheduler.rescheduleAll()
        }
        setContent {
            DespiertaYaTheme {
                Surface(Modifier.fillMaxSize()) { AppNavigation() }
            }
        }
    }
}
