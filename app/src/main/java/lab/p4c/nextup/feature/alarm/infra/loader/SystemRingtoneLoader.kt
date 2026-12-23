package lab.p4c.nextup.feature.alarm.infra.loader

import android.content.Context
import android.media.RingtoneManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import lab.p4c.nextup.core.domain.alarm.model.AlarmSound

data class SystemTone(
    val title: String,
    val sound: AlarmSound.System
)

object SystemRingtoneLoader {

    private val alarmLoadMutex = Mutex()

    @Volatile
    private var cachedAlarmSounds: List<SystemTone>? = null

    /** A process-local snapshot for immediate display while the current list is refreshed. */
    fun cachedSystemAlarms(): List<SystemTone>? = cachedAlarmSounds

    suspend fun loadSystemAlarms(context: Context): List<SystemTone> = withContext(Dispatchers.IO) {
        alarmLoadMutex.withLock {
            loadTones(context.applicationContext, RingtoneManager.TYPE_ALARM)
                .distinctBy { it.sound }
                .also { cachedAlarmSounds = it }
        }
    }

    fun loadSystemNotifications(context: Context): List<SystemTone> =
        loadTones(context, RingtoneManager.TYPE_NOTIFICATION)

    fun loadSystemRingtones(context: Context): List<SystemTone> =
        loadTones(context, RingtoneManager.TYPE_RINGTONE)

    private fun loadTones(context: Context, type: Int): List<SystemTone> {
        val manager = RingtoneManager(context).apply {
            setType(type)
        }

        return manager.cursor.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX)
                    val uri = manager.getRingtoneUri(cursor.position) ?: continue
                    add(SystemTone(title = title, sound = AlarmSound.System(uri.toString())))
                }
            }
        }
    }
}
