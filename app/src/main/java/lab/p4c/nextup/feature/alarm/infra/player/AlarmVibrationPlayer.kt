package lab.p4c.nextup.feature.alarm.infra.player

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import lab.p4c.nextup.core.domain.alarm.model.AlarmVibrationPattern

internal fun AlarmVibrationPattern.toVibrationEffect(repeat: Boolean): VibrationEffect {
    val timings = when (this) {
        AlarmVibrationPattern.DEFAULT -> longArrayOf(0, 800, 400)
        AlarmVibrationPattern.SHORT -> longArrayOf(0, 200, 400)
        AlarmVibrationPattern.LONG -> longArrayOf(0, 1500, 700)
    }
    return VibrationEffect.createWaveform(timings, if (repeat) 0 else -1)
}

internal fun Context.getAlarmVibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java)
    }

internal class AlarmVibrationPreviewPlayer(context: Context) {
    private val vibrator = context.applicationContext.getAlarmVibrator()
    private var hasPreview = false

    fun play(pattern: AlarmVibrationPattern) {
        val target = vibrator ?: return
        if (!target.hasVibrator()) return
        runCatching {
            target.vibrate(
                pattern.toVibrationEffect(repeat = false),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
            )
            hasPreview = true
        }.onFailure { Log.w("AlarmVibrationPreview", "Vibration preview failed", it) }
    }

    fun stop() {
        if (!hasPreview) return
        vibrator?.cancel()
        hasPreview = false
    }
}
