package lab.p4c.nextup.feature.privacy.data

import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PrivacyConsent {
    NOT_DECIDED, GRANTED, DECLINED;

    val isGranted: Boolean get() = this == GRANTED
}

interface PrivacyConsentStorage {
    fun read(): PrivacyConsent
    fun write(consent: PrivacyConsent): Boolean
}

interface OptionalDataCollection {
    fun enable(sendPendingCrashReports: Boolean)
    fun disable()
}

class PrivacyConsentManager(
    private val storage: PrivacyConsentStorage,
    private val collection: OptionalDataCollection,
) {
    private val _consent = MutableStateFlow(storage.read())
    val consent = _consent.asStateFlow()

    @Synchronized
    fun initialize() {
        if (_consent.value.isGranted) {
            collection.enable(sendPendingCrashReports = true)
        } else {
            collection.disable()
        }
    }

    @Synchronized
    fun setConsent(granted: Boolean) {
        // Stop sending even if persisting a withdrawal fails.
        if (!granted) collection.disable()

        val next = if (granted) PrivacyConsent.GRANTED else PrivacyConsent.DECLINED
        if (!storage.write(next)) throw IOException("Could not persist privacy consent")

        if (granted) {
            // Reports saved before this new consent must not be uploaded.
            collection.enable(sendPendingCrashReports = false)
        }
        _consent.value = next
    }
}
