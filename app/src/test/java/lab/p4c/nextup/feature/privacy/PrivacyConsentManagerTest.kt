package lab.p4c.nextup.feature.privacy

import java.io.IOException
import lab.p4c.nextup.feature.privacy.data.OptionalDataCollection
import lab.p4c.nextup.feature.privacy.data.PrivacyConsent
import lab.p4c.nextup.feature.privacy.data.PrivacyConsentManager
import lab.p4c.nextup.feature.privacy.data.PrivacyConsentStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PrivacyConsentManagerTest {
    @Test
    fun firstLaunchDoesNotStartCollection() {
        val fixture = Fixture()
        fixture.manager.initialize()
        assertEquals(PrivacyConsent.NOT_DECIDED, fixture.manager.consent.value)
        assertEquals(listOf("disable"), fixture.calls)
    }

    @Test
    fun consentIsSavedBeforeStartingCollectionAndDiscardsOldReports() {
        val fixture = Fixture()
        fixture.manager.setConsent(true)
        assertEquals(listOf("save:GRANTED", "enable:false"), fixture.calls)
        assertEquals(PrivacyConsent.GRANTED, fixture.manager.consent.value)
    }

    @Test
    fun refusalIsRememberedAcrossAppRestarts() {
        val fixture = Fixture()
        fixture.manager.setConsent(false)
        val restarted = PrivacyConsentManager(fixture.storage, fixture.collection)
        restarted.initialize()
        assertEquals(PrivacyConsent.DECLINED, restarted.consent.value)
        assertEquals(listOf("disable", "save:DECLINED", "disable"), fixture.calls)
    }

    @Test
    fun returningConsentingUserCanSendPreviousCrashReports() {
        val fixture = Fixture(PrivacyConsent.GRANTED)
        fixture.manager.initialize()
        assertEquals(listOf("enable:true"), fixture.calls)
    }

    @Test
    fun withdrawalStopsCollectionAndDoesNotResumeAfterRestart() {
        val fixture = Fixture(PrivacyConsent.GRANTED)
        fixture.manager.setConsent(false)
        val restarted = PrivacyConsentManager(fixture.storage, fixture.collection)
        restarted.initialize()
        assertEquals(PrivacyConsent.DECLINED, restarted.consent.value)
        assertEquals(listOf("disable", "save:DECLINED", "disable"), fixture.calls)
    }

    @Test
    fun failedConsentSaveNeverStartsCollection() {
        val fixture = Fixture()
        fixture.storage.canWrite = false
        assertThrows(IOException::class.java) { fixture.manager.setConsent(true) }
        assertEquals(PrivacyConsent.NOT_DECIDED, fixture.manager.consent.value)
        assertEquals(listOf("save:GRANTED"), fixture.calls)
    }

    @Test
    fun failedWithdrawalSaveStillStopsCollection() {
        val fixture = Fixture(PrivacyConsent.GRANTED)
        fixture.storage.canWrite = false
        assertThrows(IOException::class.java) { fixture.manager.setConsent(false) }
        assertEquals(listOf("disable", "save:DECLINED"), fixture.calls)
    }

    private class Fixture(initial: PrivacyConsent = PrivacyConsent.NOT_DECIDED) {
        val calls = mutableListOf<String>()
        val storage = FakeStorage(initial, calls)
        val collection = object : OptionalDataCollection {
            override fun enable(sendPendingCrashReports: Boolean) {
                calls += "enable:$sendPendingCrashReports"
            }
            override fun disable() { calls += "disable" }
        }
        val manager = PrivacyConsentManager(storage, collection)
    }

    private class FakeStorage(
        private var consent: PrivacyConsent,
        private val calls: MutableList<String>,
    ) : PrivacyConsentStorage {
        var canWrite = true
        override fun read() = consent
        override fun write(consent: PrivacyConsent): Boolean {
            calls += "save:$consent"
            if (canWrite) this.consent = consent
            return canWrite
        }
    }
}
