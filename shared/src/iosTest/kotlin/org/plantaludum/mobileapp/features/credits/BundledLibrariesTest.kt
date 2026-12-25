package org.plantaludum.mobileapp.features.credits

import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.di.creditsModule
import org.plantaludum.mobileapp.features.credits.domain.Library
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Reads the list that this build exported, through the bindings of the app. On iOS only: the
 * resources of the app are not reachable from a test on the Android host.
 */
class BundledLibrariesTest {

    private suspend fun bundled(): List<Library> {
        val repository = koinApplication { modules(creditsModule) }.koin.get<LibraryRepository>()
        return assertIs<Result.Success<List<Library>>>(repository.libraries()).data
    }

    @Test
    fun theIosBuildListsAppAuthForIosWithItsVersionAndItsLicenceAndNotAppAuthForAndroid() = runTest {
        val libraries = bundled()

        val appAuth = assertNotNull(libraries.firstOrNull { it.name == "AppAuth for iOS" }, libraries.joinToString { it.name })
        assertTrue(appAuth.version.orEmpty().first().isDigit(), appAuth.version)
        assertEquals("Apache License 2.0", appAuth.licenseName)
        assertTrue(appAuth.licenseText.orEmpty().startsWith("Apache License"), appAuth.licenseText?.take(40))
        assertEquals("https://github.com/openid/AppAuth-iOS", appAuth.website)
        assertNull(libraries.firstOrNull { it.name == "AppAuth for Android" || it.id == "net.openid:appauth" })
    }

    @Test
    fun theBundledListIsOrderedByNameAndHoldsTheLibrariesOfTheIosBuild() = runTest {
        val libraries = bundled()

        assertEquals(libraries.map { it.name.lowercase() }.sorted(), libraries.map { it.name.lowercase() })
        assertNotNull(libraries.firstOrNull { it.id == "io.ktor:ktor-client-darwin" })
        assertNull(libraries.firstOrNull { it.id == "io.ktor:ktor-client-okhttp" })
    }
}
