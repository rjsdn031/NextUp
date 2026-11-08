package lab.p4c.nextup.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import androidx.navigation.navDeepLink
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.feature.alarm.ui.list.AlarmListScreen
import lab.p4c.nextup.feature.alarm.ui.add.AddAlarmScreen
import lab.p4c.nextup.feature.alarm.ui.edit.EditAlarmScreen
import lab.p4c.nextup.feature.alarm.ui.picker.AlarmSnoozePickerRoute
import lab.p4c.nextup.feature.alarm.ui.picker.AlarmSoundPickerRoute
import lab.p4c.nextup.feature.settings.ui.AlarmSettingsScreen
import lab.p4c.nextup.feature.settings.ui.BlockTargetSettingsRoute
import lab.p4c.nextup.feature.settings.ui.experiment.ExperimentInfoScreen
import lab.p4c.nextup.feature.goal.ui.GoalScreen
import lab.p4c.nextup.feature.usage.ui.UsageDetailRoute
import lab.p4c.nextup.feature.usage.ui.UsageStatsScreen

private object Routes {
    const val SETTINGS = "settings"
    const val TARGET_SETTINGS = "blockTargets"
    const val EXPERIMENT_INFO = "experimentInfo"
    const val ALARMLIST = "alarm/list"
    const val ADD = "add"
    const val SOUND_PICKER = "alarm/sound-picker"
    const val SNOOZE_PICKER = "alarm/snooze-picker"
    const val EDIT = "edit/{id}"
    const val USAGEGRAPH = "usage_graph"
    const val USAGELIST = "usage"                 // 리스트
    const val USAGEDETAIL = "usage/detail/{pkg}?startMs={startMs}&endMs={endMs}"
    const val GOAL = "goal"
}

@Composable
fun AppRoot() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.ALARMLIST
    ) {
        composable(Routes.ALARMLIST) {
            AlarmListScreen(navController = navController)
        }
        composable(Routes.ADD) {
            AddAlarmScreen(navController = navController)
        }
        composable(Routes.SOUND_PICKER) {
            AlarmSoundPickerRoute(
                onSelect = { sound, title ->
                    val prev = navController.previousBackStackEntry ?: return@AlarmSoundPickerRoute
                    val handle = prev.savedStateHandle

                    when (sound) {
                        is AlarmSound.Asset -> {
                            handle["selectedSoundType"] = "asset"
                            handle["selectedSoundValue"] = sound.resName
                        }

                        is AlarmSound.System -> {
                            handle["selectedSoundType"] = "system"
                            handle["selectedSoundValue"] = sound.uri
                        }

                        is AlarmSound.Custom -> {
                            handle["selectedSoundType"] = "custom"
                            handle["selectedSoundValue"] = sound.uri
                        }
                    }

                    handle["selectedSoundTitle"] = title

                    navController.popBackStack()
                }
            )
        }
        composable(Routes.SNOOZE_PICKER) {
            AlarmSnoozePickerRoute(navController)
        }
        composable(Routes.SETTINGS) {
            AlarmSettingsScreen(navController)
        }
        composable(Routes.TARGET_SETTINGS) {
            BlockTargetSettingsRoute(onBack = { navController.popBackStack() })
        }
        composable(Routes.EXPERIMENT_INFO) {
            ExperimentInfoScreen(navController)
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: return@composable
            EditAlarmScreen(alarmId = id, navController = navController)
        }

        composable(
            route = Routes.GOAL,
            deepLinks = listOf(navDeepLink { uriPattern = "app://nextup/goal" }),
        ) {
            GoalScreen(onBack = {
                if (!navController.popBackStack()) {
                    navController.navigate(Routes.ALARMLIST) { launchSingleTop = true }
                }
            })
        }

        navigation(
            route = Routes.USAGEGRAPH,
            startDestination = Routes.USAGELIST
        ) {
            composable(Routes.USAGELIST) {
                UsageStatsScreen(navController = navController)
            }

            composable(
                route = Routes.USAGEDETAIL,
                arguments = listOf(
                    navArgument("pkg") { type = NavType.StringType },
                    navArgument("startMs") { type = NavType.StringType },
                    navArgument("endMs") { type = NavType.StringType }
                )
            ) {
                UsageDetailRoute(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
