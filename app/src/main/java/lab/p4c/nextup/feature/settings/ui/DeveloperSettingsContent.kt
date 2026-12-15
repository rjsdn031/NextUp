package lab.p4c.nextup.feature.settings.ui

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable

/** Settings extension points implemented separately by each build type. */
internal class DeveloperSettingsContent(
    val topBarActions: @Composable () -> Unit = {},
    val items: LazyListScope.() -> Unit = {},
    val dialogs: @Composable () -> Unit = {},
)
