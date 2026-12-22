package lab.p4c.nextup.feature.settings.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import lab.p4c.nextup.R
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleIconButton
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.platform.permission.AccessibilityPermission
import lab.p4c.nextup.platform.permission.BatteryOptimizationPermission
import lab.p4c.nextup.platform.permission.ExactAlarmPermission
import lab.p4c.nextup.platform.permission.MicrophonePermission
import lab.p4c.nextup.platform.permission.NotificationPermission
import lab.p4c.nextup.platform.permission.OverlayPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionSettingsRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    var permissions by rememberPermissionSettingsState()
    val microphoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissions = readPermissionSettings(context)
        val activity = context as? Activity
        if (!granted && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.RECORD_AUDIO,
            )
        ) {
            MicrophonePermission.openSettings(context)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.permission_settings_title)) },
                navigationIcon = {
                    ThrottleIconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
            )
        },
    ) { innerPadding ->
        if (permissions.allGranted) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.permission_settings_complete),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!permissions.batteryIgnored) {
                    item(key = "battery") {
                        PermissionSettingsCard(
                            title = "배터리 최적화 제외",
                            summary = "절전 중 알람 지연 방지에 권장",
                            onClick = { BatteryOptimizationPermission.openOptimizationSettings(context) },
                        )
                    }
                }
                if (!permissions.exactGranted) {
                    item(key = "exact_alarm") {
                        PermissionSettingsCard(
                            title = "정확한 알람",
                            summary = "허용 필요 (Android 12+)",
                            onClick = { ExactAlarmPermission.request(context) },
                        )
                    }
                }
                if (!permissions.overlayGranted) {
                    item(key = "overlay") {
                        PermissionSettingsCard(
                            title = "오버레이 권한",
                            summary = "앱 위에 그리기 필요",
                            onClick = { OverlayPermission.request(context) },
                        )
                    }
                }
                if (!permissions.accessibilityEnabled) {
                    item(key = "accessibility") {
                        PermissionSettingsCard(
                            title = "접근성 서비스",
                            summary = "비활성화됨 (차단 기능 사용 시 필요)",
                            onClick = { AccessibilityPermission.openSettings(context) },
                        )
                    }
                }
                if (!permissions.notificationsGranted) {
                    item(key = "notifications") {
                        PermissionSettingsCard(
                            title = "알림 허용",
                            summary = "알람 알림/풀스크린 표시 위해 권장",
                            onClick = { NotificationPermission.openSettings(context) },
                        )
                    }
                }
                if (!permissions.microphoneGranted) {
                    item(key = "microphone") {
                        PermissionSettingsCard(
                            title = "마이크 권한",
                            summary = "음성 인식 해제 기능 사용 시 필요",
                            onClick = { microphoneLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionSettingsCard(
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = {
                Text(text = summary, color = NextUpThemeTokens.colors.primaryMuted)
            },
            trailingContent = { ThrottleButton(onClick = onClick) { Text("설정") } },
        )
    }
}

internal data class PermissionSettingsState(
    val batteryIgnored: Boolean,
    val exactGranted: Boolean,
    val overlayGranted: Boolean,
    val accessibilityEnabled: Boolean,
    val notificationsGranted: Boolean,
    val microphoneGranted: Boolean,
) {
    val allGranted: Boolean
        get() = batteryIgnored && exactGranted && overlayGranted && accessibilityEnabled &&
            notificationsGranted && microphoneGranted
}

@Composable
internal fun rememberPermissionSettingsState(): MutableState<PermissionSettingsState> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissions = remember(context) { mutableStateOf(readPermissionSettings(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions.value = readPermissionSettings(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return permissions
}

private fun readPermissionSettings(context: Context) = PermissionSettingsState(
    batteryIgnored = BatteryOptimizationPermission.isIgnoring(context),
    exactGranted = ExactAlarmPermission.canSchedule(context),
    overlayGranted = OverlayPermission.canDraw(context),
    accessibilityEnabled = AccessibilityPermission.isEnabled(context),
    notificationsGranted = NotificationPermission.isGranted(context),
    microphoneGranted = MicrophonePermission.isGranted(context),
)
