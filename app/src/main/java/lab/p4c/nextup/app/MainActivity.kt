package lab.p4c.nextup.app

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject
import lab.p4c.nextup.core.domain.alarm.usecase.RescheduleAllEnabledAlarms
import lab.p4c.nextup.platform.permission.ExactAlarmPermission
import lab.p4c.nextup.feature.alarm.infra.player.AlarmRingingState
import lab.p4c.nextup.feature.alarm.infra.scheduler.AlarmReceiver
import lab.p4c.nextup.app.ui.AppRoot
import lab.p4c.nextup.app.ui.theme.NextUpTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var rescheduleAlarms: RescheduleAllEnabledAlarms
    @Inject lateinit var ringingState: AlarmRingingState
    private var hadExactAlarmPermission: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NextUpTheme {
                AppRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val granted = ExactAlarmPermission.canSchedule(this)
        val shouldRestore = hadExactAlarmPermission == false && granted
        hadExactAlarmPermission = granted
        // A denied notification/full-screen permission must not hide the stop controls
        // when the user explicitly opens the app during playback.
        ringingState.currentAlarmId()?.let { id ->
            startActivity(AlarmReceiver.buildRingingIntent(this, id))
        }
        if (shouldRestore) lifecycleScope.launch {
            try {
                rescheduleAlarms()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainActivity", "Could not restore alarms after permission grant", e)
            }
        }
    }
}
