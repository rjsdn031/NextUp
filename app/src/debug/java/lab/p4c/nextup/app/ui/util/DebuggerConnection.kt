package lab.p4c.nextup.app.ui.util

import android.os.Debug
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val DEBUGGER_CHECK_INTERVAL_MILLIS = 500L

@Composable
internal fun rememberDebuggerConnected(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val connected by produceState(Debug.isDebuggerConnected(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                value = Debug.isDebuggerConnected()
                delay(DEBUGGER_CHECK_INTERVAL_MILLIS)
            }
        }
    }
    return connected
}
