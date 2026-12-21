package lab.p4c.nextup.feature.privacy.infra

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType
import com.google.firebase.crashlytics.FirebaseCrashlytics
import lab.p4c.nextup.feature.privacy.data.OptionalDataCollection

class FirebaseDataCollection(private val context: Context) : OptionalDataCollection {
    @Volatile
    private var maySendPendingReports = false

    override fun enable(sendPendingCrashReports: Boolean) {
        if (defaultApp() == null) checkNotNull(FirebaseApp.initializeApp(context))
        val analytics = FirebaseAnalytics.getInstance(context)
        analytics.setConsent(consentSettings(ConsentStatus.GRANTED))
        analytics.setAnalyticsCollectionEnabled(true)

        // Automatic upload opt-out only applies on the next process start.
        // Keep it off and explicitly send reports from a previous consented run.
        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.setCrashlyticsCollectionEnabled(false)
        maySendPendingReports = sendPendingCrashReports
        crashlytics.checkForUnsentReports().addOnSuccessListener { hasReports ->
            if (hasReports) {
                if (maySendPendingReports) crashlytics.sendUnsentReports()
                else crashlytics.deleteUnsentReports()
            }
        }
    }

    override fun disable() {
        maySendPendingReports = false
        // Refusing consent must not initialize any Firebase SDK.
        if (defaultApp() == null) return
        FirebaseAnalytics.getInstance(context).apply {
            setAnalyticsCollectionEnabled(false)
            setConsent(consentSettings(ConsentStatus.DENIED))
            resetAnalyticsData()
        }
        FirebaseCrashlytics.getInstance().apply {
            setCrashlyticsCollectionEnabled(false)
            deleteUnsentReports()
        }
    }

    private fun defaultApp(): FirebaseApp? = FirebaseApp.getApps(context)
        .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }

    private fun consentSettings(analytics: ConsentStatus) = mapOf(
        ConsentType.ANALYTICS_STORAGE to analytics,
        ConsentType.AD_STORAGE to ConsentStatus.DENIED,
        ConsentType.AD_USER_DATA to ConsentStatus.DENIED,
        ConsentType.AD_PERSONALIZATION to ConsentStatus.DENIED,
    )
}
