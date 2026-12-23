package lab.p4c.nextup.feature.goal.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleOutlinedButton
import lab.p4c.nextup.feature.alarm.ui.components.AlarmTimePicker
import lab.p4c.nextup.platform.permission.NotificationPermission

private val ReminderTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun GoalReminderSettings(viewModel: GoalReminderSettingsViewModel = hiltViewModel()) {
    val context = LocalContext.current
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        ListItem(
            headlineContent = { Text("목표 입력 알림") },
            supportingContent = {
                Text(
                    if (viewModel.isLoading) "시간을 불러오는 중"
                    else "매일 ${viewModel.reminderTime.format(ReminderTimeFormatter)}",
                )
            },
            trailingContent = {
                ThrottleButton(
                    enabled = !viewModel.isLoading && !viewModel.isSaving,
                    onClick = {
                        viewModel.clearError()
                        showTimePicker = true
                    },
                ) { Text("변경") }
            },
        )
        if (!showTimePicker) viewModel.errorMessage?.let { message ->
            Text(
                message,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (showTimePicker && !viewModel.isLoading) {
        GoalReminderTimeDialog(
            initialTime = viewModel.reminderTime,
            isSaving = viewModel.isSaving,
            errorMessage = viewModel.errorMessage,
            onDismiss = { showTimePicker = false },
            onSave = { time ->
                viewModel.saveTime(time) { scheduled ->
                    showTimePicker = false
                    val missingPermissions = buildList {
                        if (!scheduled) add("정확한 알람")
                        if (!NotificationPermission.isGranted(context)) add("알림")
                    }
                    if (missingPermissions.isNotEmpty()) {
                        Toast.makeText(
                            context,
                            "시간은 저장했어요. 권한 설정에서 ${missingPermissions.joinToString("·")} 권한을 허용해 주세요.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            },
        )
    }
}

@Composable
private fun GoalReminderTimeDialog(
    initialTime: LocalTime,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (LocalTime) -> Unit,
) {
    var hour by rememberSaveable { mutableIntStateOf(initialTime.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initialTime.minute) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).padding(horizontal = 16.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("목표 입력 알림 시간", style = MaterialTheme.typography.titleLarge)
                AlarmTimePicker(
                    hour = hour,
                    minute = minute,
                    onTimeChange = { newHour, newMinute ->
                        hour = newHour
                        minute = newMinute
                    },
                    use24h = true,
                )
                errorMessage?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ThrottleOutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("취소") }
                    ThrottleButton(
                        onClick = { onSave(LocalTime.of(hour, minute)) },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("저장") }
                }
            }
        }
    }
}
