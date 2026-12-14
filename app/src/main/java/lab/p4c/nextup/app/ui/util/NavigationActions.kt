package lab.p4c.nextup.app.ui.util

import androidx.lifecycle.Lifecycle
import androidx.navigation.NavController

/** A callback retained by an outgoing screen must not operate on the new current destination. */
fun NavController.canNavigateFrom(source: Lifecycle): Boolean =
    source.currentState == Lifecycle.State.RESUMED && currentBackStackEntry?.lifecycle === source

fun NavController.navigateFrom(source: Lifecycle, route: String): Boolean {
    if (!canNavigateFrom(source)) return false
    navigate(route) { launchSingleTop = true }
    return true
}

/** Preserve the last destination; a standalone deep-link screen may instead return to its home. */
fun NavController.popBackStackFrom(source: Lifecycle, fallbackRoute: String? = null): Boolean {
    // Save completion may arrive while the app is paused; it still belongs to this destination.
    if (source.currentState == Lifecycle.State.DESTROYED || currentBackStackEntry?.lifecycle !== source) {
        return false
    }
    if (previousBackStackEntry != null) return popBackStack()
    if (fallbackRoute == null || currentDestination?.route == fallbackRoute) return false

    navigate(fallbackRoute) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
    return true
}
