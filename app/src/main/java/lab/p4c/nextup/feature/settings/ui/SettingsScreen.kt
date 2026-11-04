package lab.p4c.nextup.feature.settings.ui

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import dagger.hilt.android.EntryPointAccessors
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleIconButton
import lab.p4c.nextup.app.ui.components.ThrottleOutlinedButton
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.app.ui.util.clickableThrottle
import lab.p4c.nextup.feature.settings.ui.debug.SettingsDebugUiEvent
import lab.p4c.nextup.feature.settings.ui.debug.SettingsDebugViewModel
import lab.p4c.nextup.platform.permission.AccessibilityPermission
import lab.p4c.nextup.platform.permission.BatteryOptimizationPermission
import lab.p4c.nextup.platform.permission.ExactAlarmPermission
import lab.p4c.nextup.platform.permission.MicrophonePermission
import lab.p4c.nextup.platform.permission.NotificationPermission
import lab.p4c.nextup.platform.permission.OverlayPermission
import lab.p4c.nextup.platform.permission.SpeechSettingsIntents
import lab.p4c.nextup.platform.permission.UsageAccessPermission
import lab.p4c.nextup.platform.telemetry.permission.PermissionTelemetryEntryPoint

private const val ADMIN_MODE_PASSWORD = "wakeupnextup"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSettingsScreen(navController: NavController) {
    val settingsVm: SettingsViewModel = hiltViewModel()
    val settingsUi by settingsVm.ui.collectAsState()
    val debugVm: SettingsDebugViewModel = hiltViewModel()
    val isExportingDebugData by debugVm.isExporting.collectAsState()

    val ctx = LocalContext.current

    var exactGranted by remember { mutableStateOf(ExactAlarmPermission.canSchedule(ctx)) }
    var overlayGranted by remember { mutableStateOf(OverlayPermission.canDraw(ctx)) }
    var a11yEnabled by remember { mutableStateOf(AccessibilityPermission.isEnabled(ctx)) }
    var usageGranted by remember { mutableStateOf(UsageAccessPermission.isGranted(ctx)) }
    var notifGranted by remember { mutableStateOf(NotificationPermission.isGranted(ctx)) }
    var batteryIgnored by remember { mutableStateOf(BatteryOptimizationPermission.isIgnoring(ctx)) }
    var micGranted by remember { mutableStateOf(MicrophonePermission.isGranted(ctx)) }

    val lifecycleOwner = LocalLifecycleOwner.current

    var isAdminMode by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var adminPasswordInput by remember { mutableStateOf("") }

    val app = ctx.applicationContext
    val tracker = remember {
        EntryPointAccessors.fromApplication(
            app,
            PermissionTelemetryEntryPoint::class.java
        ).permissionChangeTracker()
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                exactGranted = ExactAlarmPermission.canSchedule(ctx)
                overlayGranted = OverlayPermission.canDraw(ctx)
                a11yEnabled = AccessibilityPermission.isEnabled(ctx)
                usageGranted = UsageAccessPermission.isGranted(ctx)
                notifGranted = NotificationPermission.isGranted(ctx)
                batteryIgnored = BatteryOptimizationPermission.isIgnoring(ctx)
                micGranted = MicrophonePermission.isGranted(ctx)

                tracker.checkAndLog(source = "APP_FLOW")
                settingsVm.refreshExperimentInfo()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }



    LaunchedEffect(Unit) {
        debugVm.events.collect { e ->
            when (e) {
                is SettingsDebugUiEvent.Toast ->
                    Toast.makeText(ctx, e.message, Toast.LENGTH_SHORT).show()
                is SettingsDebugUiEvent.ShareFile -> {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = e.mimeType
                        putExtra(Intent.EXTRA_STREAM, e.uri)
                        putExtra(Intent.EXTRA_SUBJECT, e.fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    ctx.startActivity(
                        Intent.createChooser(sendIntent, "Share debug export file")
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    ThrottleIconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    ThrottleIconButton(
                        onClick = {
                            adminPasswordInput = ""
                            showAdminDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Admin mode"
                        )
                    }
                }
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
                Card(modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        headlineContent = { Text("Participant information") },
                        supportingContent = {
                            Text(settingsUi.experimentInfoEntry.supportingText)
                        },
                        trailingContent = {
                            if (settingsUi.experimentInfoEntry.isCompleted) {
                                ThrottleOutlinedButton(
                                    onClick = { navController.navigate("experimentInfo") }
                                ) {
                                    Text(settingsUi.experimentInfoEntry.buttonText)
                                }
                            } else {
                                ThrottleButton(
                                    onClick = { navController.navigate("experimentInfo") }
                                ) {
                                    Text(settingsUi.experimentInfoEntry.buttonText)
                                }
                            }
                        }
                    )
                }
            }

            item {
                PermissionCard(
                    title = "Exact alarm",
                    granted = exactGranted,
                    grantedText = "Allowed",
                    deniedText = "Permission required (Android 12+)",
                    onClick = { ExactAlarmPermission.request(ctx) }
                )
            }

            item {
                PermissionCard(
                    title = "Overlay permission",
                    granted = overlayGranted,
                    grantedText = "Allowed",
                    deniedText = "Draw over apps permission required",
                    onClick = { OverlayPermission.request(ctx) }
                )
            }

            item {
                PermissionCard(
                    title = "Accessibility service",
                    granted = a11yEnabled,
                    grantedText = "Enabled",
                    deniedText = "Disabled (required for app blocking)",
                    onClick = { AccessibilityPermission.openSettings(ctx) }
                )
            }

            item {
                PermissionCard(
                    title = "Usage access",
                    granted = usageGranted,
                    grantedText = "Allowed",
                    deniedText = "Required to detect app usage",
                    onClick = { UsageAccessPermission.request(ctx) }
                )
            }

            item {
                PermissionCard(
                    title = "Notifications",
                    granted = notifGranted,
                    grantedText = "Allowed",
                    deniedText = "Recommended for alarm notifications and full-screen alerts",
                    onClick = { NotificationPermission.openSettings(ctx) }
                )
            }

            item {
                PermissionCard(
                    title = "Battery optimization",
                    granted = batteryIgnored,
                    grantedText = "Excluded",
                    deniedText = "Recommended to prevent delayed alarms in power-saving mode",
                    onClick = { BatteryOptimizationPermission.openOptimizationSettings(ctx) }
                )
            }

            item {
                PermissionCard(
                    title = "Microphone",
                    granted = micGranted,
                    grantedText = "Allowed",
                    deniedText = "Required for voice unlock",
                    onClick = {
                        (ctx as? Activity)?.let {
                            if (!MicrophonePermission.isGranted(it)) {
                                MicrophonePermission.request(it)
                            } else {
                                MicrophonePermission.openSettings(it)
                            }
                        }
                    }
                )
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
                        headlineContent = { Text("Blocked apps") },
                        supportingContent = { Text("Choose apps to block with the overlay after dismissing an alarm") },
                        trailingContent = {
                            ThrottleButton(
                                onClick = { navController.navigate("blockTargets") }
                            ) {
                                Text("Set")
                            }
                        }
                    )
                }
            }

            if (isAdminMode) {
                settingsDebugItems(
                    onNavigateUsage = { navController.navigate("usage") },
                    onClearTodaySurvey = { debugVm.clearTodaySurvey() },
                    onTestSurveyReminder = { debugVm.scheduleSurveyReminderInTenSec() },
                    onTestUploader = { debugVm.triggerUploaderInSeconds(ctx, 10) },
                    onTestUsageUpload = { debugVm.triggerUsageUploadInSeconds(ctx, 10) },
                    onTestTelemetryUpload = { debugVm.triggerTelemetryUploadInSeconds(ctx, 10) },
                    isExportingDebugData = isExportingDebugData,
                    onExportDebugData = { debugVm.exportDebugData() },
                )
            }
        }
    }

    if (showAdminDialog) {
        AdminModePasswordDialog(
            password = adminPasswordInput,
            onPasswordChange = { adminPasswordInput = it },
            onDismiss = { showAdminDialog = false },
            onConfirm = {
                if (adminPasswordInput == ADMIN_MODE_PASSWORD) {
                    isAdminMode = true
                    showAdminDialog = false
                    Toast.makeText(ctx, "Admin mode enabled", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(ctx, "Incorrect password", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

private fun LazyListScope.settingsDebugItems(
    onNavigateUsage: () -> Unit,
    onClearTodaySurvey: () -> Unit,
    onTestSurveyReminder: () -> Unit,
    onTestUploader: () -> Unit,
    onTestUsageUpload: () -> Unit,
    onTestTelemetryUpload: () -> Unit,
    isExportingDebugData: Boolean,
    onExportDebugData: () -> Unit,
) {
    item {
        Text(
            text = "Developer",
            style = MaterialTheme.typography.titleSmall,
            color = NextUpThemeTokens.colors.textMuted
        )
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Export data") },
                supportingContent = {
                    Text("Share the Room DB, telemetry files, and upload cache as a ZIP")
                },
                trailingContent = {
                    ThrottleButton(
                        onClick = onExportDebugData,
                        enabled = !isExportingDebugData,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileDownload,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isExportingDebugData) "Creating" else "Export")
                    }
                }
            )
        }
    }

    item {
        val x = NextUpThemeTokens.colors
        val ctx = LocalContext.current

        Card(
            shape = MaterialTheme.shapes.medium,
        ) {
            ListItem(
                headlineContent = { Text("Speech recognition settings") },
                supportingContent = {
                    Text(
                        text = "Check speech recognition and offline language settings",
                        color = x.textSecondary
                    )
                },
                trailingContent = {
                    ThrottleButton(
                        onClick = { SpeechSettingsIntents.openSpeechRecognitionSettings(ctx) }
                    ) {
                        Text("Open")
                    }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Usage stats screen") },
                supportingContent = { Text("Open the usage screen") },
                modifier = Modifier.clickableThrottle { onNavigateUsage() }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Clear today's survey data") },
                supportingContent = { Text("Remove today's survey data stored in Room") },
                trailingContent = {
                    ThrottleButton(onClick = onClearTodaySurvey) { Text("Clear") }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Test survey reminder") },
                supportingContent = { Text("Schedule a survey reminder in 10 seconds") },
                trailingContent = {
                    ThrottleButton(onClick = onTestSurveyReminder) { Text("Schedule") }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Test uploader") },
                supportingContent = { Text("Trigger the uploader alarm in 10 seconds (Android 12+)") },
                trailingContent = {
                    ThrottleButton(onClick = onTestUploader) { Text("Run") }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Upload usage now") },
                supportingContent = { Text("Collect usage, enqueue it, and trigger upload in 10 seconds") },
                trailingContent = {
                    ThrottleButton(onClick = onTestUsageUpload) { Text("Run") }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Upload telemetry now") },
                supportingContent = { Text("Enqueue telemetry and trigger upload in 10 seconds") },
                trailingContent = {
                    ThrottleButton(onClick = onTestTelemetryUpload) { Text("Run") }
                }
            )
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    granted: Boolean,
    grantedText: String,
    deniedText: String,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val x = NextUpThemeTokens.colors

    val statusColor = when {
        granted -> x.textMuted
        else -> x.primaryMuted
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = c.surface,
            contentColor = c.onSurface
        )
    ) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = {
                Text(
                    text = if (granted) grantedText else deniedText,
                    color = statusColor
                )
            },
            trailingContent = {
                if (!granted) {
                    ThrottleButton(onClick = onClick) {
                        Text("Set")
                    }
                }
            }
        )
    }
}

@Composable
private fun AdminModePasswordDialog(
    password: String,
    onPasswordChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admin mode") },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                singleLine = true,
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
            )
        },
        confirmButton = {
            ThrottleButton(onClick = onConfirm) { Text("OK") }
        },
        dismissButton = {
            ThrottleOutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
