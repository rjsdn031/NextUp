package lab.p4c.nextup.app.ui.util

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.foundation.clickable

fun Modifier.clickableThrottle(
    onClick: () -> Unit
): Modifier {
    return clickableThrottle(enabled = true, onClick = onClick)
}

fun Modifier.clickableThrottle(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    return composed {
        clickable(
            enabled = enabled,
            onClick = rememberThrottledClick(onClick, enabled),
        )
    }
}
