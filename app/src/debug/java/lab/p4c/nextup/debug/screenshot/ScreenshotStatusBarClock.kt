package lab.p4c.nextup.debug.screenshot

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Uses the SystemUI screenshot clock without changing the device's actual date/time. */
@Composable
internal fun ScreenshotStatusBarClock(hhmm: String?) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(context, lifecycleOwner, hhmm) {
        val clock = ScreenshotDemoClock(context)
        val lifecycle = lifecycleOwner.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> clock.show(hhmm)
                Lifecycle.Event.ON_PAUSE -> clock.restore()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            clock.show(hhmm)
        }

        onDispose {
            lifecycle.removeObserver(observer)
            clock.restore()
        }
    }
}

private class ScreenshotDemoClock(private val context: Context) {
    companion object {
        private var activeClock: ScreenshotDemoClock? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var pendingClock: Runnable? = null

    private fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.DUMP) == PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun show(hhmm: String?) {
        if (hhmm == null) {
            restore()
            return
        }
        if (!hasPermission() || Settings.Global.getInt(context.contentResolver, "sysui_demo_allowed", 0) != 1) {
            return
        }
        cancelPendingClock()
        activeClock = this
        // Use the settings observer: Android 15's enter/exit broadcasts can fail in SystemUI.
        Settings.Global.putInt(context.contentResolver, "sysui_tuner_demo_on", 1)
        pendingClock = Runnable {
            if (activeClock === this) command("clock", hhmm)
        }.also {
            handler.postDelayed(it, 150L)
        }
    }

    fun restore() {
        cancelPendingClock()
        // A previous Activity may be disposed after the next Activity has already resumed.
        if (activeClock === this && hasPermission()) {
            activeClock = null
            Settings.Global.putInt(context.contentResolver, "sysui_tuner_demo_on", 0)
        }
    }

    private fun cancelPendingClock() {
        pendingClock?.let(handler::removeCallbacks)
        pendingClock = null
    }

    private fun command(command: String, hhmm: String? = null) {
        context.sendBroadcast(
            Intent("com.android.systemui.demo")
                .setPackage("com.android.systemui")
                .putExtra("command", command)
                .apply { if (hhmm != null) putExtra("hhmm", hhmm) }
        )
    }
}
