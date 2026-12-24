package org.plantaludum.mobileapp.core.auth.service

import org.plantaludum.mobileapp.core.analytics.AuthOrigin
import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class AppEntryTest {

    private fun tokens(expiresIn: Duration) = TokenSet(
        accessToken = "access", refreshToken = "refresh",
        idToken = testIdToken("user-123"), expiresAt = Clock.System.now() + expiresIn,
    )

    private fun TestScope.entry(auth: SessionAuthenticator, choice: FakeGuestChoiceStore) =
        AppEntry(testSessionRepository(auth, backgroundScope, choice = choice), choice)

    private suspend fun AppEntry.decided() = entryPoint.first { it != AppEntryPoint.Loading }

    @Test
    fun nothingIsDecidedWhileTheSessionIsRestored() = runTest {
        val stored = CompletableDeferred<TokenSet?>()
        val auth = TestAuthenticator(currentTokens = { stored.await() })
        val entry = entry(auth, FakeGuestChoiceStore(initial = true))

        assertEquals(AppEntryPoint.Loading, entry.entryPoint.first())

        stored.complete(null)
        assertEquals(AppEntryPoint.Main, entry.decided())
    }

    @Test
    fun aSessionOpensTheMainAreaWithOrWithoutAChoice() = runTest {
        listOf(false, true).forEach { remembered ->
            val auth = TestAuthenticator(stored = tokens(5.minutes))
            assertEquals(AppEntryPoint.Main, entry(auth, FakeGuestChoiceStore(remembered)).decided())
        }
    }

    @Test
    fun aRememberedGuestOpensTheMainArea() = runTest {
        assertEquals(AppEntryPoint.Main, entry(TestAuthenticator(), FakeGuestChoiceStore(initial = true)).decided())
    }

    @Test
    fun noSessionAndNoChoiceOpenTheWelcomeScreen() = runTest {
        assertEquals(AppEntryPoint.Welcome, entry(TestAuthenticator(), FakeGuestChoiceStore()).decided())
    }

    @Test
    fun aSessionRefusedAtLaunchOpensTheWelcomeScreenForAFormerGuest() = runTest {
        val choice = FakeGuestChoiceStore(initial = true)
        val signIn = TestAuthenticator(login = { tokens(5.minutes) })
        testSessionRepository(signIn, backgroundScope, choice = choice).login(AuthOrigin.Welcome)

        val relaunch = TestAuthenticator(
            stored = tokens((-1).minutes),
            engine = tokenEndpoint(HttpStatusCode.BadRequest),
        )
        assertEquals(AppEntryPoint.Welcome, entry(relaunch, choice).decided())
    }
}
