package lab.p4c.nextup.feature.alarm.ui.util

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import lab.p4c.nextup.feature.alarm.infra.loader.SystemRingtoneLoader
import lab.p4c.nextup.feature.alarm.infra.loader.SystemTone

data class SystemAlarmSoundsState(
    val sounds: List<SystemTone> = emptyList(),
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
)

@Composable
fun rememberSystemAlarmSounds(context: Context, reloadKey: Int = 0): State<SystemAlarmSoundsState> {
    val appContext = context.applicationContext
    return produceState(
        initialValue = SystemAlarmSoundsState(
            sounds = SystemRingtoneLoader.cachedSystemAlarms().orEmpty(),
        ),
        key1 = appContext,
        key2 = reloadKey,
    ) {
        value = value.copy(isLoading = true, loadFailed = false)
        try {
            value = SystemAlarmSoundsState(
                sounds = SystemRingtoneLoader.loadSystemAlarms(appContext),
                isLoading = false,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("SystemAlarmSounds", "Failed to load system alarm sounds", e)
            value = value.copy(isLoading = false, loadFailed = true)
        }
    }
}
