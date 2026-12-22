package org.plantaludum.mobileapp.features.onboarding

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.TokenSet
import org.plantaludum.mobileapp.core.auth.service.SessionAuthenticator
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.core.database.maintenance.CacheMaintenanceDao
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhotoRepository
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeState
import org.plantaludum.mobileapp.features.onboarding.presentation.welcome.WelcomeViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

private class SignedOutAuthenticator : SessionAuthenticator {
    override suspend fun login(): TokenSet = error("unused")
    override suspend fun register(): TokenSet = error("unused")
    override suspend fun currentTokens(): TokenSet? = null
    override suspend fun logout() = Unit
    override suspend fun refresh(refreshToken: String, idToken: String): TokenSet = error("unused")
}

private class NoCacheMaintenance : CacheMaintenanceDao {
    override suspend fun clearQuizzes() = Unit
    override suspend fun clearTaxons() = Unit
}

private class FixedWelcomePhotoRepository(
    private val answer: Result<List<WelcomePhoto>, DataError.Remote>,
) : WelcomePhotoRepository {
    override suspend fun getPhotos() = answer
}

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.shownState(answer: Result<List<WelcomePhoto>, DataError.Remote>): WelcomeState {
        val session = SessionRepository(SignedOutAuthenticator(), NoCacheMaintenance(), backgroundScope)
        val viewModel = WelcomeViewModel(FixedWelcomePhotoRepository(answer), session)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        return viewModel.state.value
    }

    @Test
    fun theKeptPhotosFillTheGrid() = runTest(dispatcher) {
        val photos = List(8) { welcomePhoto(it) }

        assertEquals(photos, shownState(Result.Success(photos)).backgroundPhotos)
    }

    @Test
    fun aFailureLeavesTheGridEmptyWithoutAMessageOrBlockingTheSignIn() = runTest(dispatcher) {
        val state = shownState(Result.Error(DataError.Remote.NO_INTERNET))

        assertEquals(emptyList(), state.backgroundPhotos)
        assertNull(state.errorMessage)
        assertFalse(state.isAuthenticating)
        assertFalse(state.isLoggedIn)
    }
}
