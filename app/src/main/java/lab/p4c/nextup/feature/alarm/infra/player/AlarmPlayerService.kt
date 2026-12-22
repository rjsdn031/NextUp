package lab.p4c.nextup.feature.alarm.infra.player

import android.R
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.IBinder
import android.os.PowerManager.PARTIAL_WAKE_LOCK
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import lab.p4c.nextup.feature.alarm.infra.scheduler.AlarmReceiver
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import androidx.core.net.toUri
import lab.p4c.nextup.platform.permission.NotificationPermission
import kotlin.getValue

@AndroidEntryPoint
class AlarmPlayerService : Service() {

    @Inject lateinit var ringingState: AlarmRingingState
    @Inject lateinit var ringingSession: AlarmRingingSession

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private var originalAlarmVolume: Int? = null
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var timeoutJob: Job? = null
    private var fadeJob: Job? = null

    private var currentSessionId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        vibrator = applicationContext.getAlarmVibrator()
    }

    private fun createAlarmAudioAttributes() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun boostAlarmVolume() {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        originalAlarmVolume = current
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, max, 0)
    }

    private fun restoreAlarmVolume() {
        originalAlarmVolume?.let {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, it, 0)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        cancelRingTimeout()
        fadeJob?.cancel()
        stopAndReleasePlayerSafely()
        vibrator?.cancel()

        currentSessionId++

        boostAlarmVolume()
        val sessionId = currentSessionId

        val id = intent?.getIntExtra(AlarmReceiver.EXTRA_ALARM_ID, -1) ?: -1
        if (id <= 0) {
            stopSelf()
            return START_NOT_STICKY
        }

        ringingState.setRinging(true, id)
        val sessionToken = ringingSession.begin(id)

        startForeground(id, buildNotification("알람", "일어날 시간입니다!", id))

        scope.launch {
            val alarm = try {
                ringingSession.load(sessionToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AlarmPlayer", "Could not load alarm id=$id", e)
                null
            } ?: run {
                if (sessionId == currentSessionId && ringingSession.state.value.token == sessionToken) stopSelf()
                return@launch
            }
            if (sessionId != currentSessionId) return@launch

            updateNotification(
                title = alarm.name.ifBlank { "알람" },
                body = alarm.notificationBody,
                id = id
            )

            // 재생 시작
            startRingTimeout(sessionId, sessionToken)
            startPlayback(alarm, sessionId)
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cancelRingTimeout()
        fadeJob?.cancel()
        stopAndReleasePlayerSafely()
        vibrator?.cancel()
        restoreAlarmVolume()
        scope.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        ringingState.setRinging(false)
        super.onDestroy()
    }

    private suspend fun onRingTimeout(sessionId: Int, sessionToken: Long) = withContext(NonCancellable) {
        if (sessionId != currentSessionId || ringingSession.state.value.token != sessionToken) return@withContext
        try {
            cancelRingTimeout()
            fadeJob?.cancel()

            stopAndReleasePlayerSafely()
            vibrator?.cancel()
            ringingState.setRinging(false)
            ringingSession.requestExit(sessionToken, AlarmExitAction.TIMEOUT)
            when (val result = ringingSession.completeQueued(sessionToken)) {
                is AlarmExitResult.SnoozeFailed -> Log.e("AlarmPlayer", "Auto snooze failed", result.error)
                is AlarmExitResult.Dismissed -> result.error?.let {
                    Log.e("AlarmPlayer", "Could not finish timed out alarm", it)
                }
                else -> Unit
            }
        } catch (e: Exception) {
            Log.e("AlarmPlayer", "onRingTimeout failed session=$sessionToken", e)
        } finally {
            if (sessionId == currentSessionId && ringingSession.state.value.token == sessionToken) {
                ringingState.setRinging(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun startPlayback(alarm: Alarm, sessionId: Int) {
        // 진동
        if (alarm.vibration) {
            vibrator?.vibrate(
                alarm.vibrationPattern.toVibrationEffect(repeat = true),
                createAlarmAudioAttributes(),
            )
        }

        // 사운드 (알람음 비활성화면 스킵)
        if (!alarm.alarmSoundEnabled) return

        val targetVolume = alarm.volume.toFloat().coerceIn(0f, 1f)
        val durationMs = (alarm.fadeDuration * 1000L).coerceAtLeast(0L)

        try {
            player = MediaPlayer().apply {
                setAudioAttributes(createAlarmAudioAttributes())
                setWakeMode(this@AlarmPlayerService, PARTIAL_WAKE_LOCK)
                isLooping = alarm.loopAudio

                when (val s = alarm.sound) {
                    is AlarmSound.Asset -> {
                        val resId = resources.getIdentifier(s.resName, "raw", packageName)
                        if (resId == 0) {
                            Log.e("AlarmPlayer", "Invalid asset resName=${s.resName}")
                            return
                        }
                        val uri = "android.resource://$packageName/$resId".toUri()
                        setDataSource(this@AlarmPlayerService, uri)
                    }

                    is AlarmSound.System -> {
                        val uri = s.uri.toUri()    // content://media/...
                        setDataSource(this@AlarmPlayerService, uri)
                    }

                    is AlarmSound.Custom -> {
                        val uri = s.uri.toUri()    // SAF로 선택한 파일
                        setDataSource(this@AlarmPlayerService, uri)
                    }
                }

                setVolume(0f, 0f)

                setOnPreparedListener {
                    if (sessionId != currentSessionId) return@setOnPreparedListener
                    start()
                    startFadeIn(sessionId, targetVolume, durationMs)
                }

                setOnErrorListener { _, what, extra ->
                    Log.e("AlarmPlayer", "MediaPlayer error what=$what extra=$extra")
                    true
                }

                prepareAsync()
            }

        } catch (e: Exception) {
            Log.e("AlarmPlayer", "Sound playback failed", e)
        }
    }

    private fun stopAndReleasePlayerSafely() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
    }

    private fun startRingTimeout(sessionId: Int, sessionToken: Long) {
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(RING_TIMEOUT_MS)
            onRingTimeout(sessionId, sessionToken)
        }
    }

    private fun cancelRingTimeout() {
        timeoutJob?.cancel()
        timeoutJob = null
    }

    private fun startFadeIn(sessionId: Int, target: Float, durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            if (durationMs <= 0) {
                if (sessionId == currentSessionId) player?.setVolume(target, target)
                return@launch
            }
            val steps = 20
            val stepDelay = (durationMs / steps).coerceAtLeast(1L)
            for (i in 1..steps) {
                if (sessionId != currentSessionId) return@launch      // 세션 바뀌면 중단
                val p = player ?: return@launch                        // 이미 정리되면 중단
                val v = target * (i / steps.toFloat())
                try {
                    p.setVolume(v, v)                                  // 준비 후 상태에서만 호출
                } catch (e: IllegalStateException) {
                    Log.w("AlarmPlayer", "setVolume in illegal state; session=$sessionId", e)
                    return@launch
                }
                delay(stepDelay)
            }
        }
    }

    private fun buildNotification(title: String, body: String, id: Int): Notification {
        val full = AlarmReceiver.buildRingingIntent(this, id)

        val fullPi = PendingIntent.getActivity(
            this, id, full,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullPi, true)
            .setContentIntent(fullPi)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(title: String, body: String, id: Int) {
        if (!NotificationPermission.isGranted(this)) return
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        try {
            nm.notify(id, buildNotification(title, body, id))
        } catch (e: SecurityException) {
            Log.w("AlarmPlayer", "Notifications were revoked; alarm playback continues", e)
        }
    }

    private fun createChannel() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_ID, "Alarms", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "알람 소리/진동 및 알림"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ch)
    }

    companion object {
        const val CHANNEL_ID = "alarm_channel"
        const val RING_TIMEOUT_MS = 10 * 60 * 1000L // 10 min

    }
}
