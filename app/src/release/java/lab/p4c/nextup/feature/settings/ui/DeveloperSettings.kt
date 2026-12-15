package lab.p4c.nextup.feature.settings.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavController

@Composable
internal fun rememberDeveloperSettingsContent(
    @Suppress("UNUSED_PARAMETER") navController: NavController,
): DeveloperSettingsContent = remember { DeveloperSettingsContent() }
