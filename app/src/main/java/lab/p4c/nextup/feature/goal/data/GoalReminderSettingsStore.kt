package lab.p4c.nextup.feature.goal.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import lab.p4c.nextup.core.domain.goal.DEFAULT_GOAL_REMINDER_TIME

@Singleton
class GoalReminderSettingsStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("goal_reminder_settings", Context.MODE_PRIVATE)

    fun getTime(): LocalTime {
        val defaultMinutes = DEFAULT_GOAL_REMINDER_TIME.hour * 60 + DEFAULT_GOAL_REMINDER_TIME.minute
        val minutes = preferences.getInt(KEY_MINUTE_OF_DAY, defaultMinutes)
        return if (minutes in 0 until 24 * 60) LocalTime.of(minutes / 60, minutes % 60)
        else DEFAULT_GOAL_REMINDER_TIME
    }

    /** Called on a worker thread so persistence completes before the alarm is replaced. */
    fun setTime(time: LocalTime) {
        val saved = preferences.edit()
            .putInt(KEY_MINUTE_OF_DAY, time.hour * 60 + time.minute)
            .commit()
        if (!saved) throw IOException("Could not save the goal reminder time")
    }

    private companion object {
        const val KEY_MINUTE_OF_DAY = "minute_of_day"
    }
}
