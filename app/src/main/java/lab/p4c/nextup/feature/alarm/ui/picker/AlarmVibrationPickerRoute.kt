package lab.p4c.nextup.feature.alarm.ui.picker

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import lab.p4c.nextup.app.ui.util.canNavigateFrom
import lab.p4c.nextup.app.ui.util.popBackStackFrom
import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern

@Composable
fun AlarmVibrationPickerRoute(navController: NavController) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val previousHandle = navController.previousBackStackEntry?.savedStateHandle
    val initialKey = previousHandle?.get<String>("vibrationInitialPattern")
        ?: AlarmVibrationPattern.DEFAULT.key

    AlarmVibrationPickerScreen(
        initialPattern = AlarmVibrationPattern.fromKey(initialKey),
        onBack = { navController.popBackStackFrom(lifecycle) },
        onSelect = { pattern ->
            if (!navController.canNavigateFrom(lifecycle)) return@AlarmVibrationPickerScreen
            val targetHandle = navController.previousBackStackEntry?.savedStateHandle
                ?: return@AlarmVibrationPickerScreen
            targetHandle["selectedVibrationPattern"] = pattern.key
            navController.popBackStackFrom(lifecycle)
        },
    )
}
