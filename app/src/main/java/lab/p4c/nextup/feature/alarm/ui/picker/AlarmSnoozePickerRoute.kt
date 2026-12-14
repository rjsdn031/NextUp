package lab.p4c.nextup.feature.alarm.ui.picker

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import lab.p4c.nextup.app.ui.util.canNavigateFrom
import lab.p4c.nextup.app.ui.util.popBackStackFrom

@Composable
fun AlarmSnoozePickerRoute(
    navController: NavController
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val prevHandle = navController.previousBackStackEntry?.savedStateHandle

    val initialEnabled = prevHandle?.get<Boolean>("snoozeInitialEnabled")
    val initialInterval = prevHandle?.get<Int>("snoozeInitialInterval")
    val initialMaxCount = prevHandle?.get<Int>("snoozeInitialMaxCount")

    prevHandle?.remove<Boolean>("snoozeInitialEnabled")
    prevHandle?.remove<Int>("snoozeInitialInterval")
    prevHandle?.remove<Int>("snoozeInitialMaxCount")

    AlarmSnoozePickerScreen(
        onBack = { navController.popBackStackFrom(lifecycle) },
        onApply = { enabled, interval, maxCount ->
            if (!navController.canNavigateFrom(lifecycle)) return@AlarmSnoozePickerScreen
            val targetHandle = navController.previousBackStackEntry?.savedStateHandle

            targetHandle?.set("selectedSnoozeEnabled", enabled)
            targetHandle?.set("selectedSnoozeInterval", interval)
            targetHandle?.set("selectedSnoozeMaxCount", maxCount)

            navController.popBackStackFrom(lifecycle)
        },
        initialEnabled = initialEnabled,
        initialInterval = initialInterval,
        initialMaxCount = initialMaxCount,
    )
}
