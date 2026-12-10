package lab.p4c.nextup.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import lab.p4c.nextup.app.legacy.cancelLegacyDailyDataAlarms
import lab.p4c.nextup.app.legacy.cancelLegacySurveyReminders
import lab.p4c.nextup.feature.goal.infra.GoalReminderScheduler

@HiltAndroidApp
class NextUpApp : Application() {

    override fun onCreate() {
        super.onCreate()
        cancelLegacySurveyReminders(applicationContext)
        cancelLegacyDailyDataAlarms(applicationContext)
        GoalReminderScheduler.ensureScheduled(applicationContext)
    }
}
