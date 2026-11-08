package lab.p4c.nextup.feature.goal.infra

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class GoalReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != GoalReminderScheduler.ACTION_GOAL_REMINDER) return

        try {
            GoalReminderNotifier(context).notifyDailyGoal()
        } catch (e: Exception) {
            Log.e("GoalReminderReceiver", "Failed to display the goal reminder.", e)
        } finally {
            GoalReminderScheduler.scheduleNext(context)
        }
    }
}
