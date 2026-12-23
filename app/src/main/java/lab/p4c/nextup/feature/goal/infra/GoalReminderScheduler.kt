package lab.p4c.nextup.feature.goal.infra

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.ZonedDateTime
import lab.p4c.nextup.core.domain.goal.nextGoalReminderAt
import lab.p4c.nextup.feature.goal.data.GoalReminderSettingsStore
import lab.p4c.nextup.platform.permission.ExactAlarmPermission

object GoalReminderScheduler {
    const val ACTION_GOAL_REMINDER = "lab.p4c.nextup.action.GOAL_REMINDER"
    private const val REQUEST_CODE = 9122
    private const val TAG = "GoalReminderScheduler"

    fun ensureScheduled(context: Context) {
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            reminderIntent(context),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
        )
        // Keep a due reminder intact if the app is opened just before it is delivered.
        if (existing == null) scheduleNext(context)
    }

    @Synchronized
    fun scheduleNext(context: Context, now: ZonedDateTime = ZonedDateTime.now()): Boolean {
        if (!ExactAlarmPermission.canSchedule(context)) {
            Log.w(TAG, "Exact alarm permission is required to schedule the goal reminder.")
            return false
        }

        val reminderTime = GoalReminderSettingsStore(context).getTime()
        val next = nextGoalReminderAt(now, reminderTime)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            reminderIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
        )

        try {
            // A stable PendingIntent replaces the previous reservation rather than adding another.
            context.getSystemService(AlarmManager::class.java).setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                next.toInstant().toEpochMilli(),
                pendingIntent,
            )
            Log.d(TAG, "Goal reminder scheduled at $next")
            return true
        } catch (e: SecurityException) {
            pendingIntent.cancel()
            Log.w(TAG, "Exact alarm permission was revoked before scheduling.", e)
            return false
        }
    }

    private fun reminderIntent(context: Context): Intent =
        Intent(context, GoalReminderReceiver::class.java).setAction(ACTION_GOAL_REMINDER)
}
