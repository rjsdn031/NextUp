package lab.p4c.nextup.feature.alarm.ui.picker

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class IntervalOption(val minutes: Int, val label: String)
private data class CountOption(val count: Int, val label: String)

@Composable
fun AlarmSnoozePickerScreen(
    onBack: () -> Unit,
    onApply: (enabled: Boolean, interval: Int, maxCount: Int) -> Unit,
    initialEnabled: Boolean? = null,
    initialInterval: Int? = null,
    initialMaxCount: Int? = null,
) {
    val c = MaterialTheme.colorScheme
    val t = MaterialTheme.typography
    val intervalOptions = remember {
        listOf(IntervalOption(5, "5분"), IntervalOption(10, "10분"), IntervalOption(15, "15분"), IntervalOption(30, "30분"))
    }
    val countOptions = remember {
        listOf(CountOption(3, "3회"), CountOption(5, "5회"), CountOption(Int.MAX_VALUE, "계속 반복"))
    }

    var enabled by rememberSaveable { mutableStateOf(initialEnabled ?: true) }
    var interval by rememberSaveable { mutableIntStateOf(initialInterval ?: 5) }
    var maxCount by rememberSaveable { mutableIntStateOf(initialMaxCount ?: Int.MAX_VALUE) }

    AlarmPickerScaffold(
        title = "다시 울림",
        onBack = onBack,
        onConfirm = { onApply(enabled, interval, maxCount) },
    ) {
        item {
            ListItem(
                headlineContent = { Text("사용 중", style = t.bodyLarge) },
                leadingContent = { Icon(Icons.Default.Snooze, contentDescription = null, tint = c.primary) },
                trailingContent = { Switch(checked = enabled, onCheckedChange = { enabled = it }) },
                colors = ListItemDefaults.colors(containerColor = c.surface, headlineColor = c.onSurface),
            )
        }
        item { AlarmPickerSectionTitle("간격") }
        intervalOptions.forEach { option ->
            item {
                AlarmPickerOptionRow(
                    title = option.label,
                    selected = interval == option.minutes,
                    onClick = { interval = option.minutes },
                    icon = Icons.Default.Timer,
                )
            }
        }
        item {
            Spacer(Modifier.height(20.dp))
            AlarmPickerSectionTitle("반복")
        }
        countOptions.forEach { option ->
            item {
                AlarmPickerOptionRow(
                    title = option.label,
                    selected = maxCount == option.count,
                    onClick = { maxCount = option.count },
                    icon = Icons.Default.Repeat,
                )
            }
        }
    }
}
