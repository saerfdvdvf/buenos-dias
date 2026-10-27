package com.despiertaya.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.despiertaya.app.alarm.BatteryCheck
import com.despiertaya.app.alarm.RingingController
import com.despiertaya.app.alarm.RingingService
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
            BatteryCheck.scheduleNext(this@MainActivity)
        }
        setContent {
            DespiertaYaTheme {
                Surface(Modifier.fillMaxSize()) { AppNavigation() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // If an alarm is ringing (for example when notifications are blocked), go straight to the challenge.
        if (RingingController.session.value != null) startActivity(RingingService.screenIntent(this))
    }
}
