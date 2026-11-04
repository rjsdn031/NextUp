package lab.p4c.nextup.feature.alarm.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import lab.p4c.nextup.feature.alarm.ui.util.NextTriggerFormatter
import lab.p4c.nextup.core.domain.system.TimeProvider
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.core.domain.alarm.usecase.UpsertAlarmAndReschedule
import lab.p4c.nextup.core.common.time.indicesToDays
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.service.NextTriggerCalculator
import java.time.ZoneId

data class AddAlarmUiState(
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "",
    val repeatDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),     // 1=월..7=일
    val skipHolidays: Boolean = false,

    val alarmSoundEnabled: Boolean = true,
    val ringtoneName: String = "Default alarm",
    val sound: AlarmSound = AlarmSound.Asset("test_sound"),

    val vibration: Boolean = true,
    val volume: Float = 0.8f,                      // 0..1
    val fadeSeconds: Int = 0,
    val loop: Boolean = true,

    val snoozeEnabled: Boolean = true,
    val snoozeInterval: Int = 5,
    val maxSnoozeCount: Int = Int.MAX_VALUE,

    val isPreviewing: Boolean = false,
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val nextTriggerText: String? = null,

    val isFirstAlarm: Boolean = false
) {
    val canSave: Boolean =
        !isBusy && hour in 0..23 && minute in 0..59 && label.length <= 30
}

sealed interface AddAlarmEvent {
    data object Saved : AddAlarmEvent
    data class SaveFailed(val message: String) : AddAlarmEvent
}

@HiltViewModel
class AddAlarmViewModel @Inject constructor(
    private val repo: AlarmRepository,
    private val upsert: UpsertAlarmAndReschedule,
    private val timeProvider: TimeProvider,
    private val nextTrigger: NextTriggerCalculator,
) : ViewModel() {

    private val _ui = MutableStateFlow(AddAlarmUiState())
    val ui = _ui.asStateFlow()

    private val _events = MutableSharedFlow<AddAlarmEvent>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val existing = repo.getAll()
            val isFirst = existing.isEmpty()

            _ui.value = _ui.value.copy(isFirstAlarm = isFirst)

            recalcNextTrigger()
        }
    }

    /* ---------- Update ---------- */
    fun updateTime(h: Int, m: Int) {
        _ui.value = _ui.value.copy(hour = h, minute = m)
        recalcNextTrigger()
    }

    fun updateLabel(s: String) {
        _ui.value = _ui.value.copy(label = s)
    }

    fun updateDays(days: List<Int>) {
        _ui.value = _ui.value.copy(repeatDays = days); recalcNextTrigger()
    }

    fun toggleSkipHolidays(b: Boolean) {
        _ui.value = _ui.value.copy(skipHolidays = b); recalcNextTrigger()
    }

    fun toggleAlarmSound(enabled: Boolean): Boolean {
        if (isMandatoryAlarm() && !enabled) {
            return false // 거부됨
        }

        val s = _ui.value
        _ui.value = s.copy(
            alarmSoundEnabled = enabled,
            isPreviewing = if (!enabled) false else s.isPreviewing
        )
        return true
    }

    fun selectSound(name: String, sound: AlarmSound) {
        _ui.value = _ui.value.copy(
            ringtoneName = name,
            sound = sound,
            isPreviewing = false
        )
    }

    fun toggleVibration(b: Boolean): Boolean {
        if (isMandatoryAlarm() && !b) {
            return false
        }
        _ui.value = _ui.value.copy(vibration = b)
        return true
    }

    fun updateVolume(v: Float): Boolean {
        val min = if (isMandatoryAlarm()) 0.2f else 0f
        val next = v.coerceIn(min, 1f)

        val rejected = isMandatoryAlarm() && v < min

        _ui.value = _ui.value.copy(volume = next)
        return !rejected
    }

    fun toggleSnoozeEnabled(b: Boolean): Boolean {
        if (isMandatoryAlarm()) return false
        _ui.value = _ui.value.copy(snoozeEnabled = b)
        return true
    }

    fun selectSnooze(interval: Int, count: Int): Boolean {
        if (isMandatoryAlarm()) return false
        _ui.value = _ui.value.copy(snoozeInterval = interval, maxSnoozeCount = count)
        return true
    }

    /* ---------- Save ---------- */
    fun save() = viewModelScope.launch {
        val s = _ui.value
        if (!s.canSave) return@launch
        _ui.value = s.copy(isBusy = true)

        try {
            val existing = repo.getAll()
            val isFirst = existing.isEmpty()

            val assignedId = if (isFirst) 1 else 0

            val fixed = if (isFirst) {
                s.copy(
                    repeatDays = listOf(1, 2, 3, 4, 5, 6, 7),
                    skipHolidays = false,
                    alarmSoundEnabled = true,
                    vibration = true,
                    volume = s.volume.coerceIn(0.2f, 1f),
                    snoozeEnabled = true,
                    snoozeInterval = 5,
                    maxSnoozeCount = Int.MAX_VALUE,
                )
            } else {
                s
            }

            val alarm = Alarm(
                id = assignedId,
                hour = fixed.hour,
                minute = fixed.minute,
                days = fixed.repeatDays.indicesToDays(),
                skipHolidays = fixed.skipHolidays,
                enabled = true,
                sound = fixed.sound,
                alarmSoundEnabled = fixed.alarmSoundEnabled,
                volume = fixed.volume.toDouble(),
                fadeDuration = fixed.fadeSeconds,
                name = fixed.label,
                notificationBody = "Time to wake up",
                loopAudio = fixed.loop,
                vibration = fixed.vibration,
                warningNotificationOnKill = true,
                androidFullScreenIntent = true,
                snoozeEnabled = fixed.snoozeEnabled,
                snoozeInterval = fixed.snoozeInterval,
                maxSnoozeCount = fixed.maxSnoozeCount,
            )

            upsert(alarm)
            _events.emit(AddAlarmEvent.Saved)
        } catch (e: Exception) {
            val msg = "Failed to save alarm: ${e.message}"
            _ui.value = _ui.value.copy(errorMessage = msg)
            _events.emit(AddAlarmEvent.SaveFailed(msg))
        } finally {
            _ui.value = _ui.value.copy(isBusy = false)
        }
    }

    private fun isMandatoryAlarm(): Boolean = _ui.value.isFirstAlarm

    private fun recalcNextTrigger() {
        val s = _ui.value

        val nowLocal = timeProvider.nowLocal()
        val nowZdt = nowLocal.atZone(ZoneId.systemDefault())

        val probe = Alarm(
            id = 0,
            hour = s.hour,
            minute = s.minute,
            days = s.repeatDays.indicesToDays(),
            skipHolidays = s.skipHolidays,
            enabled = true,

            sound = s.sound,
//            assetAudioPath = s.ringtonePath,
            alarmSoundEnabled = s.alarmSoundEnabled,
//            ringtoneName = s.ringtoneName,
            volume = s.volume.toDouble(),
            fadeDuration = s.fadeSeconds,
            name = s.label,
            notificationBody = "Time to wake up",
            loopAudio = s.loop,
            vibration = s.vibration,
            warningNotificationOnKill = true,
            androidFullScreenIntent = true,
            snoozeEnabled = s.snoozeEnabled,
            snoozeInterval = s.snoozeInterval,
            maxSnoozeCount = s.maxSnoozeCount
        )

        val triggerMillis = nextTrigger.computeUtcMillis(probe, now = nowZdt)
        val line = NextTriggerFormatter.formatKor(triggerMillis, nowZdt)
        _ui.value = s.copy(nextTriggerText = line)
    }
}
