package lab.p4c.nextup.feature.alarm.infra.player

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface AlarmSnoozeStore {
    fun usedCount(alarmId: Int): Int
    fun setUsedCount(alarmId: Int, count: Int)
    fun clear(alarmId: Int)
}

class SharedPreferencesAlarmSnoozeStore @Inject constructor(
    @ApplicationContext context: Context,
) : AlarmSnoozeStore {
    private val prefs = context.getSharedPreferences("alarm_snooze", Context.MODE_PRIVATE)

    override fun usedCount(alarmId: Int): Int {
        if (!prefs.contains(instanceKey(alarmId))) {
            prefs.edit {
                putLong(instanceKey(alarmId), System.currentTimeMillis())
                putInt(usedKey(alarmId), 0)
            }
        }
        return prefs.getInt(usedKey(alarmId), 0).coerceAtLeast(0)
    }

    override fun setUsedCount(alarmId: Int, count: Int) {
        prefs.edit { putInt(usedKey(alarmId), count) }
    }

    override fun clear(alarmId: Int) {
        prefs.edit {
            remove(instanceKey(alarmId))
            remove(usedKey(alarmId))
        }
    }

    private fun instanceKey(id: Int) = "snooze_instance_$id"
    private fun usedKey(id: Int) = "snooze_used_$id"
}
