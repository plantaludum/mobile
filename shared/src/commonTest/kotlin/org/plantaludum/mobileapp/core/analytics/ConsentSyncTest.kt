package org.plantaludum.mobileapp.core.analytics

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConsentSyncTest {

    private val store = FakeConsentStore()
    private val repository = FakeConsentRepository()
    private val sync = ConsentSync(store, repository)

    @Test
    fun anAnswerToSendGoesFirstAndTheAccountIsNotRead() = runTest {
        store.stored.value = Consent.Refused
        store.pendingAnswer = "user-a" to false
        repository.account = AccountConsent.Accepted

        sync.onSessionOpened("user-a")

        assertEquals(listOf(false), repository.recorded)
        assertEquals(0, repository.reads)
        assertNull(store.pendingAnswer)
        assertEquals(Consent.Refused, store.stored.value)
    }

    @Test
    fun anAnswerToSendThatFailsAgainIsKeptAndStillApplies() = runTest {
        store.stored.value = Consent.Accepted
        store.pendingAnswer = "user-a" to true
        repository.failing = true

        sync.onSessionOpened("user-a")

        assertEquals("user-a" to true, store.pendingAnswer)
        assertEquals(Consent.Accepted, store.stored.value)
        assertEquals(0, repository.reads)
    }

    @Test
    fun anAnswerToSendIsWrittenOnADeviceThatLostIt() = runTest {
        store.pendingAnswer = "user-a" to true

        sync.onSessionOpened("user-a")

        assertEquals(Consent.Accepted, store.stored.value)
        assertEquals(listOf(true), repository.recorded)
    }

    @Test
    fun anAnswerToSendOfAnotherAccountIsDroppedAndTheAccountIsRead() = runTest {
        store.pendingAnswer = "user-a" to true
        repository.account = AccountConsent.Refused

        sync.onSessionOpened("user-b")

        assertNull(store.pendingAnswer)
        assertEquals(0, repository.recordAttempts)
        assertEquals(Consent.Refused, store.stored.value)
    }

    @Test
    fun theAnswerOfTheAccountReplacesTheOneOfTheDevice() = runTest {
        store.stored.value = Consent.Accepted
        repository.account = AccountConsent.Refused
        sync.onSessionOpened("user-a")
        assertEquals(Consent.Refused, store.stored.value)

        repository.account = AccountConsent.Accepted
        sync.onSessionOpened("user-a")
        assertEquals(Consent.Accepted, store.stored.value)

        assertEquals(0, repository.recordAttempts)
    }

    @Test
    fun theAnswerOfTheAccountIsWrittenOnADeviceWithoutOne() = runTest {
        repository.account = AccountConsent.Accepted

        sync.onSessionOpened("user-a")

        assertEquals(Consent.Accepted, store.stored.value)
    }

    @Test
    fun theAnswerOfTheDeviceIsRecordedForAnAccountWithoutOne() = runTest {
        store.stored.value = Consent.Accepted

        sync.onSessionOpened("user-a")

        assertEquals(listOf(true), repository.recorded)
        assertEquals(Consent.Accepted, store.stored.value)
        assertNull(store.pendingAnswer)
    }

    @Test
    fun nothingIsSentWhenNeitherTheAccountNorTheDeviceHasAnAnswer() = runTest {
        sync.onSessionOpened("user-a")

        assertEquals(1, repository.reads)
        assertEquals(0, repository.recordAttempts)
        assertEquals(Consent.NotAsked, store.stored.value)
    }

    @Test
    fun aFailedReadKeepsTheAnswerOfTheDevice() = runTest {
        store.stored.value = Consent.Accepted
        repository.failing = true

        sync.onSessionOpened("user-a")

        assertEquals(Consent.Accepted, store.stored.value)
        assertEquals(0, repository.recordAttempts)
        assertNull(store.pendingAnswer)
    }

    @Test
    fun aFailedReadLeavesADeviceWithoutAnswerWithoutOne() = runTest {
        repository.failing = true

        sync.onSessionOpened("user-a")

        assertEquals(Consent.NotAsked, store.stored.value)
    }

    @Test
    fun anAnswerThatCannotBeSentIsKeptForItsAccount() = runTest {
        repository.failing = true

        sync.send("user-a", accepted = false)

        assertEquals("user-a" to false, store.pendingAnswer)
    }

    @Test
    fun theAnswerToSendIsTriedAgainOnRequest() = runTest {
        store.pendingAnswer = "user-a" to false

        sync.sendPending("user-a")

        assertEquals(listOf(false), repository.recorded)
        assertNull(store.pendingAnswer)
    }

    @Test
    fun aStorageFailureDoesNotStopTheSynchronisation() = runTest {
        store.failing = true
        repository.account = AccountConsent.Accepted

        sync.onSessionOpened("user-a")
        sync.send("user-a", accepted = true)

        assertEquals(Consent.NotAsked, store.stored.value)
        assertEquals(listOf(true), repository.recorded)
    }
}
