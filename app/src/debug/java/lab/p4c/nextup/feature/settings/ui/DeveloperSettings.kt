package lab.p4c.nextup.feature.settings.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.*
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
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleIconButton
import lab.p4c.nextup.app.ui.components.ThrottleOutlinedButton
import lab.p4c.nextup.app.ui.theme.NextUpThemeTokens
import lab.p4c.nextup.app.ui.util.clickableThrottle
import lab.p4c.nextup.app.ui.util.navigateFrom
import lab.p4c.nextup.app.ui.util.rememberDebuggerConnected
import lab.p4c.nextup.feature.settings.ui.debug.SettingsDebugUiEvent
import lab.p4c.nextup.feature.settings.ui.debug.SettingsDebugViewModel
import lab.p4c.nextup.platform.permission.SpeechSettingsIntents

private const val ADMIN_MODE_PASSWORD = "wakeupnextup"

@Composable
internal fun rememberDeveloperSettingsContent(navController: NavController): DeveloperSettingsContent {
    if (!rememberDebuggerConnected()) return remember { DeveloperSettingsContent() }

    val settingsVm: SettingsViewModel = hiltViewModel()
    val settingsUi by settingsVm.ui.collectAsState()
    val debugVm: SettingsDebugViewModel = hiltViewModel()
    val isExportingDebugData by debugVm.isExporting.collectAsState()
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAdminMode by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var adminPasswordInput by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) settingsVm.refreshExperimentInfo()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                        Intent.createChooser(sendIntent, "데이터 추출 파일 공유")
                    )
                }
            }
        }
    }

    return DeveloperSettingsContent(
        topBarActions = {
            ThrottleIconButton(
                onClick = {
                    adminPasswordInput = ""
                    showAdminDialog = true
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = "관리자 모드"
                )
            }
        },
        items = {
            if (isAdminMode) {
                settingsDebugItems(
                    experimentInfoEntry = settingsUi.experimentInfoEntry,
                    onNavigateExperimentInfo = { navController.navigateFrom(lifecycleOwner.lifecycle, "experimentInfo") },
                    onNavigateUsage = { navController.navigateFrom(lifecycleOwner.lifecycle, "usage") },
                    isExportingDebugData = isExportingDebugData,
                    onExportDebugData = { debugVm.exportDebugData() },
                )
            }
        },
        dialogs = {
            if (showAdminDialog) {
                AdminModePasswordDialog(
                    password = adminPasswordInput,
                    onPasswordChange = { adminPasswordInput = it },
                    onDismiss = { showAdminDialog = false },
                    onConfirm = {
                        if (adminPasswordInput == ADMIN_MODE_PASSWORD) {
                            isAdminMode = true
                            showAdminDialog = false
                            Toast.makeText(ctx, "관리자 모드 활성화", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(ctx, "비밀번호가 올바르지 않습니다", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        },
    )
}

private fun LazyListScope.settingsDebugItems(
    experimentInfoEntry: ExperimentInfoEntryUiState,
    onNavigateExperimentInfo: () -> Unit,
    onNavigateUsage: () -> Unit,
    isExportingDebugData: Boolean,
    onExportDebugData: () -> Unit,
) {
    item {
        Text(
            text = "개발자",
            style = MaterialTheme.typography.titleSmall,
            color = NextUpThemeTokens.colors.textMuted
        )
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("실험 정보 입력") },
                supportingContent = { Text(experimentInfoEntry.supportingText) },
                trailingContent = {
                    if (experimentInfoEntry.isCompleted) {
                        ThrottleOutlinedButton(onClick = onNavigateExperimentInfo) {
                            Text(experimentInfoEntry.buttonText)
                        }
                    } else {
                        ThrottleButton(onClick = onNavigateExperimentInfo) {
                            Text(experimentInfoEntry.buttonText)
                        }
                    }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("데이터 추출") },
                supportingContent = {
                    Text("Room DB, telemetry 파일, 업로드 캐시를 ZIP으로 공유")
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
                        Text(if (isExportingDebugData) "생성 중" else "추출")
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
                headlineContent = { Text("음성 인식 설정") },
                supportingContent = {
                    Text(
                        text = "음성 인식 및 오프라인 언어 설정을 확인합니다",
                        color = x.textSecondary
                    )
                },
                trailingContent = {
                    ThrottleButton(
                        onClick = { SpeechSettingsIntents.openSpeechRecognitionSettings(ctx) }
                    ) {
                        Text("열기")
                    }
                }
            )
        }
    }

    item {
        Card(modifier = Modifier.fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("사용량 통계 화면") },
                supportingContent = { Text("usage 화면으로 이동") },
                modifier = Modifier.clickableThrottle { onNavigateUsage() }
            )
        }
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
        title = { Text("관리자 모드") },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                singleLine = true,
                label = { Text("비밀번호") },
                visualTransformation = PasswordVisualTransformation(),
            )
        },
        confirmButton = {
            ThrottleButton(onClick = onConfirm) { Text("확인") }
        },
        dismissButton = {
            ThrottleOutlinedButton(onClick = onDismiss) { Text("취소") }
        }
    )
}
