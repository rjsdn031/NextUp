package lab.p4c.nextup.feature.alarm.ui.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.feature.alarm.ui.util.rememberSystemAlarmSounds

@Composable
fun AlarmSoundPickerRoute(
    onBack: () -> Unit,
    onSelect: (AlarmSound, String) -> Unit,
) {
    var reloadKey by remember { mutableIntStateOf(0) }
    val systemSounds by rememberSystemAlarmSounds(LocalContext.current, reloadKey)

    AlarmSoundPickerScreen(
        systemSounds = systemSounds.sounds,
        systemSoundsLoading = systemSounds.isLoading,
        systemSoundsLoadFailed = systemSounds.loadFailed,
        onReloadSystemSounds = { reloadKey++ },
        onBack = onBack,
        onSelect = onSelect,
    )
}
