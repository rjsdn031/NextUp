package lab.p4c.nextup.feature.settings.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import lab.p4c.nextup.R
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleIconButton
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.app.ui.util.navigateFrom
import lab.p4c.nextup.app.ui.util.popBackStackFrom
import lab.p4c.nextup.feature.privacy.ui.PrivacyConsentSettings
import lab.p4c.nextup.feature.goal.ui.GoalReminderSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSettingsScreen(navController: NavController) {
    val developerSettings = rememberDeveloperSettingsContent(navController)
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissions by rememberPermissionSettingsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("설정") },
                navigationIcon = {
                    ThrottleIconButton(onClick = { navController.popBackStackFrom(lifecycleOwner.lifecycle) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = { developerSettings.topBarActions() },
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .padding(inner)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.permission_settings_title)) },
                        supportingContent = {
                            Text(
                                stringResource(
                                    if (permissions.allGranted) R.string.permission_settings_summary_complete
                                    else R.string.permission_settings_summary,
                                ),
                            )
                        },
                        trailingContent = {
                            ThrottleButton(
                                enabled = !permissions.allGranted,
                                colors = ButtonDefaults.buttonColors(
                                    disabledContainerColor = NextUpThemeTokens.colors.surfaceHover,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                onClick = { navController.navigateFrom(lifecycleOwner.lifecycle, "permissions") },
                            ) { Text("설정") }
                        },
                    )
                }
            }

            item {
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant
                )
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text("차단할 앱 선택") },
                        supportingContent = { Text("알람 해제 후 오버레이로 차단할 앱을 선택하세요") },
                        trailingContent = {
                            ThrottleButton(
                                onClick = { navController.navigateFrom(lifecycleOwner.lifecycle, "blockTargets") }
                            ) {
                                Text("설정")
                            }
                        }
                    )
                }
            }
            item {
                GoalReminderSettings()
            }
            item {
                PrivacyConsentSettings()
            }
            developerSettings.items(this)
        }
    }
    developerSettings.dialogs()
}
