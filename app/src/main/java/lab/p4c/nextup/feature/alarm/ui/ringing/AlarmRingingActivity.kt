package lab.p4c.nextup.feature.alarm.ui.ringing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import lab.p4c.nextup.app.ui.theme.NextUpTheme
import lab.p4c.nextup.core.common.permission.ExactAlarmPermissionRequiredException
import lab.p4c.nextup.feature.alarm.infra.player.AlarmExitAction
import lab.p4c.nextup.feature.alarm.infra.player.AlarmExitPhase
import lab.p4c.nextup.feature.alarm.infra.player.AlarmExitResult
import lab.p4c.nextup.feature.alarm.infra.player.AlarmPlayerService
import lab.p4c.nextup.feature.alarm.infra.player.AlarmRingingSession
import lab.p4c.nextup.feature.alarm.infra.player.AlarmRingingState
import lab.p4c.nextup.feature.alarm.infra.scheduler.AlarmReceiver

private const val USER_LEAVE_EXIT_ARM_DELAY_MS = 500L
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@AndroidEntryPoint
class AlarmRingingActivity : ComponentActivity() {
    @Inject lateinit var session: AlarmRingingSession
    @Inject lateinit var ringingState: AlarmRingingState

    private var alarmId by mutableIntStateOf(-1)
    private val displayOwner = Any()
    private var screenOffReceiverRegistered = false
    private var userLeaveExitArmedAtMs = Long.MAX_VALUE

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) requestDefaultExit()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (!readAlarmIntent(intent, finishIfInvalid = true)) return

        ContextCompat.registerReceiver(
            this, screenOffReceiver,
            android.content.IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        screenOffReceiverRegistered = true
        onBackPressedDispatcher.addCallback(this) { requestDefaultExit() }

        setContent {
            val snapshot by session.state.collectAsStateWithLifecycle()
            val alarm = snapshot.alarm.takeIf { snapshot.alarmId == alarmId }

            LaunchedEffect(alarmId) {
                val requestedId = alarmId
                val token = session.open(requestedId)
                try {
                    if (session.load(token) == null && session.state.value.token == token) {
                        stopPlayer()
                        finish()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("AlarmRinging", "Could not load alarm id=$requestedId", e)
                    if (session.state.value.token == token && alarmId == requestedId) {
                        stopPlayer()
                        finish()
                    }
                }
            }

            LaunchedEffect(alarmId, snapshot.token, snapshot.exitPhase) {
                if (snapshot.alarmId != alarmId) return@LaunchedEffect
                val result = (snapshot.exitPhase as? AlarmExitPhase.Finished)?.result
                    ?: return@LaunchedEffect
                showExitResult(result)
                finish()
            }

            NextUpTheme {
                RingingScreen(
                    title = alarm?.name?.ifBlank { "알람" } ?: "알람",
                    body = alarm?.notificationBody ?: "일어날 시간입니다!",
                    showSnooze = alarm != null && snapshot.canSnooze && snapshot.acceptsExit,
                    snoozeMinutes = alarm?.snoozeInterval ?: 5,
                    onDismiss = { requestExit(AlarmExitAction.DISMISS) },
                    onSnooze = { requestExit(AlarmExitAction.SNOOZE) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readAlarmIntent(intent, finishIfInvalid = false)
    }

    private fun readAlarmIntent(intent: Intent, finishIfInvalid: Boolean): Boolean {
        val id = intent.getIntExtra(AlarmReceiver.EXTRA_ALARM_ID, -1)
        val playingId = ringingState.currentAlarmId()
        if (id <= 0 || (playingId != null && playingId != id)) {
            if (finishIfInvalid) finish()
            return false
        }
        setIntent(intent)
        alarmId = id
        session.open(id)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) session.attachDisplay(displayOwner, id)
        return true
    }

    override fun onStart() {
        super.onStart()
        if (alarmId > 0 && !isFinishing) session.attachDisplay(displayOwner, alarmId)
    }

    override fun onStop() {
        session.detachDisplay(displayOwner)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        userLeaveExitArmedAtMs = SystemClock.elapsedRealtime() + USER_LEAVE_EXIT_ARM_DELAY_MS
    }

    override fun onDestroy() {
        session.detachDisplay(displayOwner)
        if (screenOffReceiverRegistered) unregisterReceiver(screenOffReceiver)
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (SystemClock.elapsedRealtime() >= userLeaveExitArmedAtMs) requestDefaultExit()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_ASSIST,
        KeyEvent.KEYCODE_VOICE_ASSIST -> {
            requestDefaultExit()
            true
        }
        else -> super.onKeyDown(keyCode, event)
    }

    private fun requestDefaultExit() {
        // The session resolves this to dismissal if snoozing is disabled or exhausted.
        requestExit(AlarmExitAction.SNOOZE)
    }

    private fun requestExit(action: AlarmExitAction) {
        val snapshot = session.state.value
        if (snapshot.alarmId != alarmId) return
        if (!session.requestExit(snapshot.token, action)) return
        stopPlayer()
        lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
            session.completeQueued(snapshot.token)
        }
    }

    private fun stopPlayer() {
        ringingState.setRinging(false)
        stopService(Intent(this, AlarmPlayerService::class.java))
    }

    private fun showExitResult(result: AlarmExitResult) {
        when (result) {
            is AlarmExitResult.Snoozed -> if (result.notifyUser) {
                val nextTime = Instant.ofEpochMilli(result.triggerAtUtcMillis)
                    .atZone(ZoneId.systemDefault()).format(timeFormatter)
                Toast.makeText(
                    this,
                    "${result.intervalMinutes}분 후 알람이 다시 울립니다 ($nextTime)",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            is AlarmExitResult.SnoozeFailed -> {
                Log.e("AlarmRinging", "Snooze scheduling failed id=$alarmId", result.error)
                val message = if (result.error is ExactAlarmPermissionRequiredException) result.error.message
                    else "다시 울림을 예약하지 못했습니다. 권한 설정을 확인해 주세요."
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
            is AlarmExitResult.Dismissed -> result.error?.let {
                Log.e("AlarmRinging", "Could not finish alarm id=$alarmId", it)
            }
            AlarmExitResult.AlarmMissing -> Unit
        }
    }
}
