package lab.p4c.nextup.feature.alarm.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import lab.p4c.nextup.app.ui.components.ThrottleButton
import lab.p4c.nextup.app.ui.components.ThrottleOutlinedButton
import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern
import lab.p4c.nextup.feature.alarm.infra.player.AlarmVibrationPreviewPlayer

@Composable
fun AlarmVibrationOptionRow(
    checked: Boolean,
    pattern: AlarmVibrationPattern,
    onCheckedChange: (Boolean) -> Unit,
    onPatternChange: (AlarmVibrationPattern) -> Unit,
    enabled: Boolean = true,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    AlarmOptionRow(
        title = "진동",
        subtitle = if (checked) pattern.label else "사용 안 함",
        checked = checked,
        onCheckedChange = onCheckedChange,
        onClick = if (checked) ({ showPicker = true }) else null,
        enabled = enabled,
    )

    if (showPicker && checked && enabled) {
        AlarmVibrationPatternDialog(
            initialPattern = pattern,
            onDismiss = { showPicker = false },
            onApply = {
                showPicker = false
                onPatternChange(it)
            },
        )
    }
}

@Composable
private fun AlarmVibrationPatternDialog(
    initialPattern: AlarmVibrationPattern,
    onDismiss: () -> Unit,
    onApply: (AlarmVibrationPattern) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = remember(context) { AlarmVibrationPreviewPlayer(context) }
    var selectedKey by rememberSaveable(initialPattern.key) { mutableStateOf(initialPattern.key) }

    DisposableEffect(preview, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) preview.stop()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            preview.stop()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("진동 패턴") },
        text = {
            Column(Modifier.selectableGroup()) {
                AlarmVibrationPattern.entries.forEach { pattern ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedKey == pattern.key,
                                role = Role.RadioButton,
                                onClick = {
                                    selectedKey = pattern.key
                                    preview.play(pattern)
                                },
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selectedKey == pattern.key, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(pattern.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                pattern.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            ThrottleButton(onClick = { onApply(AlarmVibrationPattern.fromKey(selectedKey)) }) {
                Text("적용")
            }
        },
        dismissButton = { ThrottleOutlinedButton(onClick = onDismiss) { Text("취소") } },
    )
}

private val AlarmVibrationPattern.label: String
    get() = when (this) {
        AlarmVibrationPattern.DEFAULT -> "기본"
        AlarmVibrationPattern.SHORT -> "짧게"
        AlarmVibrationPattern.LONG -> "길게"
    }

private val AlarmVibrationPattern.description: String
    get() = when (this) {
        AlarmVibrationPattern.DEFAULT -> "일정한 간격으로 진동합니다"
        AlarmVibrationPattern.SHORT -> "짧게 끊어서 진동합니다"
        AlarmVibrationPattern.LONG -> "길게 진동한 뒤 잠시 쉽니다"
    }
