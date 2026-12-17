package lab.p4c.nextup.feature.alarm.ui.picker

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.feature.alarm.ui.util.rememberSystemAlarmSounds

@Composable
fun AlarmSoundPickerRoute(
    onBack: () -> Unit,
    onSelect: (AlarmSound, String) -> Unit,
) {
    val systemSounds = rememberSystemAlarmSounds(LocalContext.current)

    AlarmSoundPickerScreen(
        systemSounds = systemSounds,
        onBack = onBack,
        onSelect = onSelect,
    )
}
