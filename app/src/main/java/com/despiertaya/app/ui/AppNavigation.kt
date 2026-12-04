package com.despiertaya.app.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.despiertaya.app.R
import com.despiertaya.app.container
import com.despiertaya.app.ui.alarms.AlarmListScreen
import com.despiertaya.app.ui.alarms.AlarmListViewModel
import com.despiertaya.app.ui.alarms.StreakHeader
import com.despiertaya.app.ui.editor.AlarmEditorScreen
import com.despiertaya.app.ui.editor.AlarmEditorViewModel
import com.despiertaya.app.ui.editor.AwakeCheckSection
import com.despiertaya.app.ui.checkup.CheckupScreen
import com.despiertaya.app.ui.editor.ChallengeSection
import com.despiertaya.app.ui.legal.LicensesScreen
import com.despiertaya.app.ui.legal.PrivacyScreen
import com.despiertaya.app.ui.onboarding.FlashWarningDialog
import com.despiertaya.app.ui.onboarding.OnboardingScreen
import com.despiertaya.app.ui.profiles.ProfilesScreen
import com.despiertaya.app.ui.profiles.ProfilesViewModel
import com.despiertaya.app.ui.settings.HolidaysScreen
import com.despiertaya.app.ui.settings.SettingsScreen
import com.despiertaya.app.ui.settings.SettingsViewModel
import com.despiertaya.app.ui.stats.StatsScreen
import com.despiertaya.app.ui.stats.StatsViewModel

object Routes {
    const val ALARMS = "alarms"
    const val EDITOR = "editor?id={id}&profile={profile}"
    const val PROFILES = "profiles"
    const val SETTINGS = "settings"
    const val STATS = "stats"
    const val CHECKUP = "checkup"
    const val ONBOARDING = "onboarding"
    const val PRIVACY = "privacy"
    const val LICENSES = "licenses"
    const val HOLIDAYS = "holidays"

    fun editor(id: Long, profile: Long?) = "editor?id=$id&profile=${profile ?: -1}"
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val container = context.container
    val loaded by container.settings.settings.collectAsState(initial = null)
    val first = loaded ?: return
    // Decided once, so finishing the tutorial does not rebuild the graph.
    val start = remember { if (first.onboardingDone) Routes.ALARMS else Routes.ONBOARDING }
    val settingsVm: SettingsViewModel = viewModel { SettingsViewModel(container) }

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.ONBOARDING) {
            val settings by settingsVm.settings.collectAsState()
            OnboardingScreen(
                flashingEnabled = settings.flashingEnabled,
                onFlashingChange = settingsVm::setFlashing,
            ) {
                settingsVm.finishOnboarding()
                if (nav.previousBackStackEntry != null) {
                    nav.popBackStack()
                } else {
                    nav.navigate(Routes.ALARMS) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                }
            }
        }
        composable(Routes.ALARMS) {
            val vm: AlarmListViewModel = viewModel { AlarmListViewModel(container) }
            val ui by vm.ui.collectAsState()
            AlarmListScreen(
                ui = ui,
                onFilter = vm::setFilter,
                onToggle = { alarm, on -> vm.setEnabled(alarm, on) },
                onDelete = { vm.delete(it) },
                onProfileToggle = { profile, on -> vm.setProfileEnabled(profile, on) },
                onOpen = { nav.navigate(Routes.editor(it, null)) },
                onCreate = { nav.navigate(Routes.editor(0, ui.filter)) },
                onManageProfiles = { nav.navigate(Routes.PROFILES) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
                onStats = { nav.navigate(Routes.STATS) },
                onQuickTest = vm::quickTest,
                header = { StreakHeader(ui.streak, ui.bestStreak) },
            )
            val current = loaded
            if (current != null && !current.flashWarningShown) {
                FlashWarningDialog(current.flashingEnabled, settingsVm::setFlashing, settingsVm::acknowledgeFlashWarning)
            }
        }
        composable(
            Routes.EDITOR,
            arguments = listOf(
                navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                navArgument("profile") { type = NavType.LongType; defaultValue = -1L },
            ),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val profile = entry.arguments?.getLong("profile")?.takeIf { it > 0 }
            val defaultName = stringResource(R.string.default_profile_name)
            val vm: AlarmEditorViewModel = viewModel { AlarmEditorViewModel(container, id, profile, defaultName) }
            val ui by vm.ui.collectAsState()
            AlarmEditorScreen(
                vm = vm,
                ui = ui,
                onClose = { nav.popBackStack() },
                challengeSection = { draft -> ChallengeSection(vm, draft) },
                extraSections = { draft -> AwakeCheckSection(vm, draft) },
            )
        }
        composable(Routes.PROFILES) {
            val vm: ProfilesViewModel = viewModel { ProfilesViewModel(container) }
            ProfilesScreen(vm, onBack = { nav.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                settingsVm,
                onBack = { nav.popBackStack() },
                onCheckup = { nav.navigate(Routes.CHECKUP) },
                onTutorial = { nav.navigate(Routes.ONBOARDING) },
                onPrivacy = { nav.navigate(Routes.PRIVACY) },
                onHolidays = { nav.navigate(Routes.HOLIDAYS) },
                onLicenses = { nav.navigate(Routes.LICENSES) },
                // Everything is gone: start again from the tutorial.
                onErased = { (context as? Activity)?.recreate() },
            )
        }
        composable(Routes.HOLIDAYS) { HolidaysScreen(settingsVm, onBack = { nav.popBackStack() }) }
        composable(Routes.PRIVACY) { PrivacyScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.LICENSES) { LicensesScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.STATS) {
            val vm: StatsViewModel = viewModel { StatsViewModel(container) }
            StatsScreen(vm, onBack = { nav.popBackStack() })
        }
        composable(Routes.CHECKUP) {
            CheckupScreen(onBack = { nav.popBackStack() })
        }
    }
}
