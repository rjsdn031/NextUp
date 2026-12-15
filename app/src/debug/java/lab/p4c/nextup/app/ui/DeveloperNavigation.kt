package lab.p4c.nextup.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import lab.p4c.nextup.app.ui.util.popBackStackFrom
import lab.p4c.nextup.app.ui.util.rememberDebuggerConnected
import lab.p4c.nextup.feature.settings.ui.experiment.ExperimentInfoScreen
import lab.p4c.nextup.feature.usage.ui.UsageDetailRoute
import lab.p4c.nextup.feature.usage.ui.UsageStatsScreen

private object DeveloperRoutes {
    const val EXPERIMENT_INFO = "experimentInfo"
    const val USAGE_GRAPH = "usage_graph"
    const val USAGE_LIST = "usage"
    const val USAGE_DETAIL = "usage/detail/{pkg}?startMs={startMs}&endMs={endMs}"
}

internal fun NavGraphBuilder.addDeveloperDestinations(navController: NavController) {
    composable(DeveloperRoutes.EXPERIMENT_INFO) { entry ->
        DebuggerOnlyScreen(navController, entry) {
            ExperimentInfoScreen(navController)
        }
    }
    navigation(
        route = DeveloperRoutes.USAGE_GRAPH,
        startDestination = DeveloperRoutes.USAGE_LIST,
    ) {
        composable(DeveloperRoutes.USAGE_LIST) { entry ->
            DebuggerOnlyScreen(navController, entry) {
                UsageStatsScreen(navController = navController)
            }
        }
        composable(
            route = DeveloperRoutes.USAGE_DETAIL,
            arguments = listOf(
                navArgument("pkg") { type = NavType.StringType },
                navArgument("startMs") { type = NavType.StringType },
                navArgument("endMs") { type = NavType.StringType },
            ),
        ) { entry ->
            DebuggerOnlyScreen(navController, entry) {
                UsageDetailRoute(onBack = { navController.popBackStackFrom(entry.lifecycle) })
            }
        }
    }
}

@Composable
private fun DebuggerOnlyScreen(
    navController: NavController,
    entry: NavBackStackEntry,
    content: @Composable () -> Unit,
) {
    if (rememberDebuggerConnected()) {
        content()
    } else {
        LaunchedEffect(entry.id) {
            if (navController.currentBackStackEntry?.id == entry.id) {
                navController.navigate("alarm/list") {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }
}
