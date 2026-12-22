package lab.p4c.nextup.feature.alarm.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import lab.p4c.nextup.core.common.permission.PermissionChecker
import lab.p4c.nextup.core.common.permission.ExactAlarmPermissionRequiredException
import lab.p4c.nextup.feature.alarm.ui.util.NextTriggerFormatter
import lab.p4c.nextup.core.domain.alarm.model.Alarm
import lab.p4c.nextup.core.domain.alarm.port.AlarmRepository
import lab.p4c.nextup.core.domain.alarm.service.NextTriggerCalculator
import lab.p4c.nextup.core.domain.alarm.usecase.DeleteAlarmAndCancel
import lab.p4c.nextup.core.domain.alarm.usecase.ToggleAlarm
import lab.p4c.nextup.core.domain.alarm.usecase.UpsertAlarmAndReschedule
import lab.p4c.nextup.core.domain.system.TimeProvider
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

data class AlarmListEvent(val message: String, val needsExactAlarmPermission: Boolean = false)

@HiltViewModel
class AlarmListViewModel @Inject constructor(
    private val repo: AlarmRepository,
    private val toggleAlarm: ToggleAlarm,
    private val upsert: UpsertAlarmAndReschedule,
    private val delete: DeleteAlarmAndCancel,
    private val timeProvider: TimeProvider,
    private val nextTrigger: NextTriggerCalculator,
    private val permissionChecker: PermissionChecker,
) : ViewModel() {

    private val _alarms = MutableStateFlow<List<Alarm>?>(null)
    val alarms: StateFlow<List<Alarm>?> = _alarms

    private val _now = MutableStateFlow(timeProvider.nowLocal().atZone(ZoneId.systemDefault()))
    val now: StateFlow<ZonedDateTime> = _now
    private val _events = MutableSharedFlow<AlarmListEvent>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repo.observe().collect { list ->
                _alarms.value = list
            }
        }

        viewModelScope.launch {
            kotlinx.coroutines.flow.flow {
                while (true) {
                    emit(timeProvider.nowLocal().atZone(ZoneId.systemDefault()))
                    delay(1_000)
                }
            }.collect { _now.value = it }
        }
    }

    fun onToggle(alarm: Alarm, enabled: Boolean) = viewModelScope.launch {
        try {
            toggleAlarm(alarm.id, enabled)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ExactAlarmPermissionRequiredException) {
            _events.emit(AlarmListEvent(e.message.orEmpty(), needsExactAlarmPermission = true))
        } catch (e: Exception) {
            _events.emit(AlarmListEvent("알람 상태를 변경하지 못했습니다. 권한 설정과 기기 저장 공간을 확인해 주세요."))
        }
    }

    fun onDelete(alarmId: Int) = viewModelScope.launch {
        delete(alarmId)
    }

    fun onUpsert(alarm: Alarm) = viewModelScope.launch {
        upsert(alarm)
    }

    fun computeNextMillis(alarm: Alarm, now: ZonedDateTime): Long =
        nextTrigger.computeUtcMillis(alarm, now)

    fun formatNext(triggerAtUtcMillis: Long): String {
        val nowZdt = timeProvider.nowLocal().atZone(ZoneId.systemDefault())
        return NextTriggerFormatter.formatKor(triggerAtUtcMillis, nowZdt, true)
    }

    fun hasExactAlarmPermission(): Boolean = permissionChecker.hasExactAlarm()
}
