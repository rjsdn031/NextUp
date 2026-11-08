package lab.p4c.nextup.app

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import dagger.hilt.android.HiltAndroidApp
import lab.p4c.nextup.app.legacy.cancelLegacySurveyReminders
import lab.p4c.nextup.feature.goal.infra.GoalReminderScheduler
import lab.p4c.nextup.feature.telemetry.infra.persist.TelemetryDailyEnqueueScheduler
import lab.p4c.nextup.feature.uploader.infra.scheduler.UploadAlarmScheduler
import lab.p4c.nextup.feature.usage.infra.persist.UsageDailyPersistScheduler

@HiltAndroidApp
class NextUpApp : Application() {

    override fun onCreate() {
        super.onCreate()
        cancelLegacySurveyReminders(applicationContext)
        GoalReminderScheduler.ensureScheduled(applicationContext)
        UsageDailyPersistScheduler.scheduleNext3AM(applicationContext)
        TelemetryDailyEnqueueScheduler.scheduleNext3AM(applicationContext)
        UploadAlarmScheduler.scheduleNext3AM(applicationContext)

        if (isDebuggable() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            UsageDailyPersistScheduler.scheduleInSecondsForDebug(applicationContext, 30)
        }
    }

    private fun isDebuggable(): Boolean {
        return (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
}
