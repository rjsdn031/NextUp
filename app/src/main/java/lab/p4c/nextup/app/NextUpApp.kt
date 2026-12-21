package lab.p4c.nextup.app

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import lab.p4c.nextup.app.legacy.cancelLegacyDailyDataAlarms
import lab.p4c.nextup.app.legacy.cancelLegacySurveyReminders
import lab.p4c.nextup.feature.goal.infra.GoalReminderScheduler
import lab.p4c.nextup.feature.privacy.data.PrivacyConsentManager

@HiltAndroidApp
class NextUpApp : Application() {

    @Inject lateinit var privacyConsentManager: PrivacyConsentManager

    override fun onCreate() {
        super.onCreate()
        runCatching { privacyConsentManager.initialize() }
            .onFailure { Log.w("NextUpApp", "Could not initialize optional data collection", it) }
        cancelLegacySurveyReminders(applicationContext)
        cancelLegacyDailyDataAlarms(applicationContext)
        GoalReminderScheduler.ensureScheduled(applicationContext)
    }
}
