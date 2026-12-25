package org.plantaludum.mobileapp.core.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.database.profile.AccountProfileEntity
import org.plantaludum.mobileapp.features.favorites.FakeProfileSource
import org.plantaludum.mobileapp.features.profile.FakeAccountProfileDao
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val USER = "user-a"
private const val OTHER = "user-b"

class AccountAvatarSourceTest {

    private val dao = FakeAccountProfileDao()
    private val profile = FakeProfileSource()
    private val source = StoredAccountAvatarSource(profile, dao)

    private suspend fun keep(subject: String, avatarUrl: String?) =
        dao.upsert(AccountProfileEntity(subject, memberSince = null, completedGameCount = 0, weekJson = "[]", fetchedAt = 1, avatarUrl = avatarUrl))

    @Test
    fun aGuestHasNoAddressEvenWhenRowsAreKept() = runTest {
        keep(USER, "https://api/a")

        assertNull(source.observe().first())
    }

    @Test
    fun theSignedInAccountGetsItsAddress() = runTest {
        keep(USER, "https://api/a")
        profile.signIn(USER)

        assertEquals("https://api/a", source.observe().first())
    }

    @Test
    fun anAccountWithoutARowOrWithoutAnAddressHasNone() = runTest {
        profile.signIn(USER)
        assertNull(source.observe().first())

        keep(USER, null)
        assertNull(source.observe().first())
    }

    @Test
    fun theAddressFollowsTheRowAndASignOutGivesNoneAtOnce() = runTest(UnconfinedTestDispatcher()) {
        val seen = mutableListOf<String?>()
        backgroundScope.launch { source.observe().toList(seen) }

        profile.signIn(USER)
        keep(USER, "https://api/a?v=1")
        keep(USER, "https://api/a?v=2")
        // The row is still kept here: the sign-out alone must hide the address.
        profile.signIn(null)

        assertEquals(listOf(null, "https://api/a?v=1", "https://api/a?v=2", null), seen)
    }

    @Test
    fun theAddressOfAnAccountIsNeverGivenToAnother() = runTest(UnconfinedTestDispatcher()) {
        keep(USER, "https://api/a")
        val seen = mutableListOf<String?>()
        backgroundScope.launch { source.observe().toList(seen) }

        profile.signIn(USER)
        profile.signIn(OTHER)
        keep(OTHER, "https://api/b")

        assertEquals(listOf(null, "https://api/a", null, "https://api/b"), seen)
    }
}
