package lab.p4c.nextup.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.integerResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import androidx.navigation.navDeepLink
import lab.p4c.nextup.R
import lab.p4c.nextup.app.ui.util.canNavigateFrom
import lab.p4c.nextup.app.ui.util.popBackStackFrom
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
    val transitionDurationMillis = integerResource(R.integer.nextup_motion_duration_medium3)
    val transitionSpec = remember(transitionDurationMillis) {
        tween<Float>(durationMillis = transitionDurationMillis, easing = LinearEasing)
    }

    NavHost(
        navController = navController,
        startDestination = Routes.ALARMLIST,
        enterTransition = { fadeIn(animationSpec = transitionSpec) },
        exitTransition = { fadeOut(animationSpec = transitionSpec) },
        popEnterTransition = { fadeIn(animationSpec = transitionSpec) },
        popExitTransition = { fadeOut(animationSpec = transitionSpec) },
    ) {
        composable(Routes.ALARMLIST) {
            AlarmListScreen(navController = navController)
        }
        composable(Routes.ADD) {
            AddAlarmScreen(navController = navController)
        }
        composable(Routes.SOUND_PICKER) { entry ->
            AlarmSoundPickerRoute(
                onSelect = { sound, title ->
                    if (!navController.canNavigateFrom(entry.lifecycle)) return@AlarmSoundPickerRoute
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

                    navController.popBackStackFrom(entry.lifecycle)
                }
            )
        }
        composable(Routes.SNOOZE_PICKER) {
            AlarmSnoozePickerRoute(navController)
        }
        composable(Routes.SETTINGS) {
            AlarmSettingsScreen(navController)
        }
        composable(Routes.TARGET_SETTINGS) { entry ->
            BlockTargetSettingsRoute(onBack = { navController.popBackStackFrom(entry.lifecycle) })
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
        ) { entry ->
            GoalScreen(onBack = {
                navController.popBackStackFrom(entry.lifecycle, fallbackRoute = Routes.ALARMLIST)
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
            ) { entry ->
                UsageDetailRoute(
                    onBack = { navController.popBackStackFrom(entry.lifecycle) }
                )
            }
        }
    }
}
