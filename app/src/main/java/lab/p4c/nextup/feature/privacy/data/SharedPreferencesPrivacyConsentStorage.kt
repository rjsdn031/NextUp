package lab.p4c.nextup.feature.privacy.data

import android.content.Context

class SharedPreferencesPrivacyConsentStorage(context: Context) : PrivacyConsentStorage {
    private val preferences = context.getSharedPreferences("privacy_consent", Context.MODE_PRIVATE)

    override fun read(): PrivacyConsent {
        if (preferences.getInt("consent_version", 0) != CONSENT_VERSION) {
            return PrivacyConsent.NOT_DECIDED
        }
        return when (preferences.getString("decision", null)) {
            PrivacyConsent.GRANTED.name -> PrivacyConsent.GRANTED
            PrivacyConsent.DECLINED.name -> PrivacyConsent.DECLINED
            else -> PrivacyConsent.NOT_DECIDED
        }
    }

    override fun write(consent: PrivacyConsent): Boolean = preferences.edit()
        .putString("decision", consent.name)
        .putInt("consent_version", CONSENT_VERSION)
        .putLong("decided_at_ms", System.currentTimeMillis())
        .commit()

    private companion object {
        const val CONSENT_VERSION = 1
    }
}
