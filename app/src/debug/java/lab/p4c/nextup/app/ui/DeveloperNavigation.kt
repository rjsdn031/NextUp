package lab.p4c.nextup.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import lab.p4c.nextup.app.ui.util.rememberDebuggerConnected
import lab.p4c.nextup.feature.settings.ui.experiment.ExperimentInfoScreen

private object DeveloperRoutes {
    const val EXPERIMENT_INFO = "experimentInfo"
}

internal fun NavGraphBuilder.addDeveloperDestinations(navController: NavController) {
    composable(DeveloperRoutes.EXPERIMENT_INFO) { entry ->
        DebuggerOnlyScreen(navController, entry) {
            ExperimentInfoScreen(navController)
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
