package org.plantaludum.mobileapp.features.profile

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.profile.data.AccountProfileSessionRefresh
import org.plantaludum.mobileapp.features.profile.data.DefaultAccountProfileRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private const val USER = "user-a"

class AccountProfileSessionRefreshTest {

    private val dao = FakeAccountProfileDao()
    private val remote = FakeAccountProfileRemote()

    private fun TestScope.start(profile: FakeProfileSource): DefaultAccountProfileRepository {
        val repository = DefaultAccountProfileRepository(dao, remote, profile, AccountGate(profile) {}, FixedCalendar(localTime(WED), paris))
        AccountProfileSessionRefresh(profile, repository, backgroundScope)
        return repository
    }

    @Test
    fun aSignInAsksForTheProfileOnceAndKeepsTheAddress() = runTest(UnconfinedTestDispatcher()) {
        val profile = FakeProfileSource()
        val repository = start(profile)
        assertEquals(0, remote.profileCalls)

        profile.signIn(USER)
        // The same account announced again, as a token refresh does, is not a new session.
        profile.signIn(USER, username = "alex")

        assertEquals(1, remote.profileCalls)
        assertNotNull(repository.observe().first()?.avatarUrl)
    }

    @Test
    fun aLaunchWithASessionAsksForTheProfileOnce() = runTest(UnconfinedTestDispatcher()) {
        start(FakeProfileSource(USER))

        assertEquals(1, remote.profileCalls)
    }

    @Test
    fun aGuestAsksNothing() = runTest(UnconfinedTestDispatcher()) {
        val profile = FakeProfileSource()
        start(profile)
        profile.signIn(null)

        assertEquals(0, remote.profileCalls)
        assertEquals(emptyList(), remote.timeZones)
    }

    @Test
    fun aSignInAfterASignOutAsksAgain() = runTest(UnconfinedTestDispatcher()) {
        val profile = FakeProfileSource(USER)
        start(profile)

        profile.signIn(null)
        profile.signIn(USER)

        assertEquals(2, remote.profileCalls)
    }

    @Test
    fun aFailedRequestLeavesTheAddressKept() = runTest(UnconfinedTestDispatcher()) {
        val profile = FakeProfileSource(USER)
        val repository = start(profile)
        val kept = repository.observe().first()?.avatarUrl
        assertNotNull(kept)

        remote.profile = Result.Error(DataError.Remote.NO_INTERNET)
        profile.signIn(null)
        profile.signIn(USER)

        assertEquals(2, remote.profileCalls)
        assertEquals(kept, repository.observe().first()?.avatarUrl)
    }
}
