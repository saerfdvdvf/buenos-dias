package com.despiertaya.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.despiertaya.app.ui.editor.ChallengeSection
import com.despiertaya.app.ui.profiles.ProfilesScreen
import com.despiertaya.app.ui.profiles.ProfilesViewModel
import com.despiertaya.app.ui.settings.SettingsScreen
import com.despiertaya.app.ui.settings.SettingsViewModel

object Routes {
    const val ALARMS = "alarms"
    const val EDITOR = "editor?id={id}&profile={profile}"
    const val PROFILES = "profiles"
    const val SETTINGS = "settings"

    fun editor(id: Long, profile: Long?) = "editor?id=$id&profile=${profile ?: -1}"
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val container = LocalContext.current.container

    NavHost(navController = nav, startDestination = Routes.ALARMS) {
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
                onStats = {},
                onQuickTest = vm::quickTest,
                header = { StreakHeader(ui.streak, ui.bestStreak) },
            )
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
            val vm: SettingsViewModel = viewModel { SettingsViewModel(container) }
            SettingsScreen(vm, onBack = { nav.popBackStack() })
        }
    }
}
