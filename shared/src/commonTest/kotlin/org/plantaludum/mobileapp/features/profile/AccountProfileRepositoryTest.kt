package org.plantaludum.mobileapp.features.profile

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.FixedCalendar
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.profile.data.DefaultAccountProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.AccountWeekDay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

private const val USER = "user-a"
private const val OTHER = "user-b"

class AccountProfileRepositoryTest {

    private val dao = FakeAccountProfileDao()
    private val remote = FakeAccountProfileRemote()
    private val profile = FakeProfileSource(USER)
    private val calendar = FixedCalendar(localTime(WED), paris)
    private val repository = DefaultAccountProfileRepository(dao, remote, profile, AccountGate(profile) {}, calendar)

    private fun failure(error: DataError.Remote) = Result.Error(error)

    @Test
    fun aRefreshKeepsWhatBothRequestsAnswered() = runTest {
        assertIs<Result.Success<Unit>>(repository.refresh())

        val kept = repository.observe().first()!!
        assertEquals(Instant.parse("2026-03-14T09:30:00Z"), kept.memberSince)
        assertEquals(12, kept.completedGameCount)
        assertEquals(List(7) { AccountWeekDay(MONDAY.plus(DatePeriod(days = it)), listOf(1, 0, 0, 2, 0, 0, 0)[it]) }, kept.week)
        assertEquals(localTime(WED), kept.fetchedAt)
        assertEquals(setOf(USER), dao.rows.value.keys)
    }

    @Test
    fun aRefreshKeepsTheAvatarAddressWithTheRow() = runTest {
        remote.profile = Result.Success(ownProfileDto(avatarUrl = "/api/v1/user-profiles/$USER/avatar?v=4"))

        repository.refresh()

        val address = repository.observe().first()?.avatarUrl
        assertEquals(dao.rows.value.getValue(USER).avatarUrl, address)
        assertEquals(true, address?.endsWith("/api/v1/user-profiles/$USER/avatar?v=4"))
        assertEquals(true, address?.contains("://"))
    }

    @Test
    fun anAnswerWithoutAnAvatarAddressOrWithABlankOneKeepsNone() = runTest {
        remote.profile = Result.Success(ownProfileDto(avatarUrl = null))
        repository.refresh()
        assertNull(repository.observe().first()!!.avatarUrl)

        remote.profile = Result.Success(ownProfileDto(avatarUrl = " "))
        repository.refresh()
        assertNull(repository.observe().first()!!.avatarUrl)
    }

    @Test
    fun theZoneOfTheDeviceIsSentByItsId() = runTest {
        repository.refresh()

        assertEquals(listOf("Europe/Paris"), remote.timeZones)
    }

    @Test
    fun aFailureOfEitherRequestKeepsNothingAndIsReturned() = runTest {
        remote.statistics = failure(DataError.Remote.SERVER)
        assertEquals(failure(DataError.Remote.SERVER), repository.refresh())
        assertEquals(emptyMap(), dao.rows.value)

        remote.statistics = Result.Success(statisticsDto())
        remote.profile = failure(DataError.Remote.REQUEST_TIMEOUT)
        assertEquals(failure(DataError.Remote.REQUEST_TIMEOUT), repository.refresh())
        assertEquals(emptyMap(), dao.rows.value)
        assertNull(repository.observe().first())
    }

    @Test
    fun aFailedRefreshLeavesTheContentKept() = runTest {
        repository.refresh()
        val kept = repository.observe().first()
        remote.profile = failure(DataError.Remote.NO_INTERNET)
        remote.statistics = Result.Success(statisticsDto(completed = 99))

        assertEquals(failure(DataError.Remote.NO_INTERNET), repository.refresh())

        assertEquals(kept, repository.observe().first())
    }

    @Test
    fun aMissingConnectionIsReturnedWhenTheTwoRequestsFailDifferently() = runTest {
        remote.profile = failure(DataError.Remote.SERVER)
        remote.statistics = failure(DataError.Remote.NO_INTERNET)

        assertEquals(failure(DataError.Remote.NO_INTERNET), repository.refresh())
    }

    @Test
    fun theTwoRequestsRunTogether() = runTest {
        // Each request waits for the other one to have started: one after the other would never end.
        val profileStarted = CompletableDeferred<Unit>()
        val statisticsStarted = CompletableDeferred<Unit>()
        remote.beforeProfile = {
            profileStarted.complete(Unit)
            statisticsStarted.await()
        }
        remote.beforeStatistics = {
            statisticsStarted.complete(Unit)
            profileStarted.await()
        }

        assertIs<Result.Success<Unit>>(repository.refresh())
    }

    @Test
    fun theContentOfAnotherAccountIsNeverReturned() = runTest {
        repository.refresh()
        val ofUser = repository.observe().first()

        profile.signIn(OTHER)
        assertNull(repository.observe().first())

        remote.profile = Result.Success(ownProfileDto(id = OTHER))
        remote.statistics = Result.Success(statisticsDto(completed = 3))
        repository.refresh()
        assertEquals(3, repository.observe().first()?.completedGameCount)

        profile.signIn(USER)
        assertEquals(ofUser, repository.observe().first())
    }

    @Test
    fun aGuestHasNoContentAndAsksNothing() = runTest {
        repository.refresh()
        profile.signIn(null)

        assertNull(repository.observe().first())
        assertIs<Result.Success<Unit>>(repository.refresh())
        assertEquals(1, remote.profileCalls)
    }

    @Test
    fun anAnswerThatArrivesAfterAChangeOfAccountIsNotKept() = runTest {
        remote.beforeStatistics = { profile.signIn(OTHER) }

        repository.refresh()

        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun anAnswerAboutAnotherAccountIsNotKept() = runTest {
        remote.profile = Result.Success(ownProfileDto(id = OTHER))

        repository.refresh()

        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun anUnknownMemberSinceDateIsKeptAsNone() = runTest {
        remote.profile = Result.Success(ownProfileDto(memberSince = null))

        repository.refresh()

        val kept = repository.observe().first()!!
        assertNull(kept.memberSince)
        assertEquals(12, kept.completedGameCount)
    }

    @Test
    fun aWeekThatCannotBeReadKeepsNothing() = runTest {
        val statistics = statisticsDto()
        remote.statistics = Result.Success(statistics.copy(week = statistics.week.map { it.copy(date = "monday") }))

        assertEquals(Result.Error(DataError.Remote.SERIALIZATION), repository.refresh())
        assertEquals(emptyMap(), dao.rows.value)
    }

    @Test
    fun aFailureOfTheDatabaseIsReturnedAndNotThrown() = runTest {
        dao.fails = true

        assertEquals(Result.Error(DataError.Local.UNKNOWN), repository.refresh())
    }
}
