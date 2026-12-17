package lab.p4c.nextup.feature.alarm.ui.components

import androidx.compose.runtime.Composable
import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern
import lab.p4c.nextup.feature.alarm.ui.util.label

@Composable
fun AlarmVibrationOptionRow(
    checked: Boolean,
    pattern: AlarmVibrationPattern,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    AlarmOptionRow(
        title = "진동",
        subtitle = if (checked) pattern.label else "사용 안 함",
        checked = checked,
        onCheckedChange = onCheckedChange,
        onClick = if (checked) onClick else null,
        enabled = enabled,
    )
}
