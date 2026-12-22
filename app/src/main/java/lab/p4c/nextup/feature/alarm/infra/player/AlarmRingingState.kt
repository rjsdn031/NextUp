package lab.p4c.nextup.feature.alarm.infra.player

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRingingState @Inject constructor() {
    @Volatile private var ringing: Boolean = false
    @Volatile private var alarmId: Int? = null

    fun setRinging(value: Boolean, id: Int? = null) {
        alarmId = if (value) id else null
        ringing = value
    }

    fun isRinging(): Boolean = ringing
    fun currentAlarmId(): Int? = if (ringing) alarmId else null
}
