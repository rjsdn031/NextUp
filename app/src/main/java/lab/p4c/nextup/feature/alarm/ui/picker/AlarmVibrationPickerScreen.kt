package lab.p4c.nextup.feature.alarm.ui.picker

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern
import lab.p4c.nextup.feature.alarm.infra.player.AlarmVibrationPreviewPlayer
import lab.p4c.nextup.feature.alarm.ui.util.label

@Composable
fun AlarmVibrationPickerScreen(
    initialPattern: AlarmVibrationPattern,
    onBack: () -> Unit,
    onSelect: (AlarmVibrationPattern) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = remember(context) { AlarmVibrationPreviewPlayer(context) }
    var selectedKey by rememberSaveable { mutableStateOf(initialPattern.key) }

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

    AlarmPickerScaffold(
        title = "진동 패턴 선택",
        onBack = onBack,
        onConfirm = { onSelect(AlarmVibrationPattern.fromKey(selectedKey)) },
    ) {
        item { AlarmPickerSectionTitle("진동 패턴") }
        AlarmVibrationPattern.entries.forEach { pattern ->
            item(key = pattern.key) {
                AlarmPickerOptionRow(
                    title = pattern.label,
                    selected = selectedKey == pattern.key,
                    onClick = {
                        selectedKey = pattern.key
                        preview.play(pattern)
                    },
                    icon = Icons.Default.Vibration,
                )
            }
        }
    }
}
