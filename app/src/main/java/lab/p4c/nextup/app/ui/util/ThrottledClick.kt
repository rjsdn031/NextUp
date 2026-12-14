package lab.p4c.nextup.app.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner

/** Ignore clicks from entering, exiting, or background screens without consuming the cooldown. */
@Composable
fun rememberThrottledClick(onClick: () -> Unit, enabled: Boolean = true): () -> Unit {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val throttle = remember(lifecycle) { ClickThrottle() }
    val currentOnClick = rememberUpdatedState(onClick)
    val currentEnabled = rememberUpdatedState(enabled)

    return remember(lifecycle, throttle) {
        {
            if (currentEnabled.value &&
                lifecycle.currentState == Lifecycle.State.RESUMED &&
                throttle.allow()
            ) {
                currentOnClick.value()
            }
        }
    }
}
