package org.plantaludum.mobileapp.features.credits

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.data.DefaultLibraryRepository
import org.plantaludum.mobileapp.features.credits.domain.Library
import org.plantaludum.mobileapp.features.credits.domain.LibraryError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRepositoryTest {

    private val android = setOf("android")
    private val ios = setOf("iosArm64", "iosSimulatorArm64")

    private var reads = 0

    private fun TestScope.repository(list: String, targets: Set<String> = android) = DefaultLibraryRepository(
        readList = {
            reads++
            list
        },
        targets = targets,
        dispatcher = StandardTestDispatcher(testScheduler),
    )

    private suspend fun DefaultLibraryRepository.list(): List<Library> = assertIs<Result.Success<List<Library>>>(libraries()).data

    private val appAuthAndroid = libraryJson("net.openid:appauth", "AppAuth for Android", "0.11.1", targets = listOf("android"))
    private val appAuthIos = libraryJson("swiftpm:AppAuth-iOS", "AppAuth for iOS", "3.0.0", targets = listOf("iosArm64", "iosSimulatorArm64"))
    private val ktor = libraryJson("io.ktor:ktor-client-core", "Ktor", "3.5.0", website = "https://ktor.io")

    @Test
    fun aLibraryIsReadWithItsNameItsVersionItsLicenceItsTextAndItsWebsite() = runTest {
        val libraries = repository(librariesJson(ktor)).list()

        assertEquals(
            listOf(Library("io.ktor:ktor-client-core", "Ktor", "3.5.0", APACHE_NAME, APACHE_TEXT, "https://ktor.io")),
            libraries,
        )
    }

    @Test
    fun theLibrariesAreOrderedByNameWithoutRegardToCase() = runTest {
        val list = librariesJson(
            libraryJson("io.insert-koin:koin-core", "Koin"),
            libraryJson("io.coil-kt.coil3:coil", "Coil"),
            libraryJson("net.openid:appauth", "appauth"),
        )

        assertEquals(listOf("appauth", "Coil", "Koin"), repository(list).list().map { it.name })
    }

    @Test
    fun twoLibrariesOfTheSameNameKeepAStableOrder() = runTest {
        val list = librariesJson(libraryJson("b:runtime", "runtime"), libraryJson("a:runtime", "Runtime"))

        assertEquals(listOf("a:runtime", "b:runtime"), repository(list).list().map { it.id })
    }

    @Test
    fun aLibraryWithoutALicenceIsListedWithItsNameAndItsVersionOnly() = runTest {
        val library = repository(librariesJson(libraryJson("example:unlicensed", "Unlicensed", "2.0.0", licenses = emptyList()))).list().single()

        assertEquals(Library("example:unlicensed", "Unlicensed", "2.0.0", null, null, null), library)
    }

    @Test
    fun aLibraryWhoseLicenceTextIsNotKnownKeepsTheNameOfItsLicence() = runTest {
        val library = repository(librariesJson(libraryJson("com.posthog:posthog", "PostHog", "1.4.0", licenses = listOf("MIT")))).list().single()

        assertEquals("MIT License", library.licenseName)
        assertNull(library.licenseText)
    }

    @Test
    fun aLibraryWithSeveralLicencesNamesThemAllAndJoinsTheTextsKnown() = runTest {
        val library = repository(librariesJson(libraryJson("example:dual", "Dual", licenses = listOf("MIT", "Apache-2.0")))).list().single()

        assertEquals("$APACHE_NAME, MIT License", library.licenseName)
        assertEquals(APACHE_TEXT, library.licenseText)
    }

    @Test
    fun aLibraryWithoutAVersionOrWithAnAddressThatIsNotAWebPageHasNone() = runTest {
        val list = librariesJson(libraryJson("example:lib", "Lib", version = null, website = "scm:git:example.org/lib.git"))

        val library = repository(list).list().single()

        assertNull(library.version)
        assertNull(library.website)
    }

    @Test
    fun androidListsTheLibrariesOfTheAndroidBuildOnly() = runTest {
        val libraries = repository(librariesJson(appAuthAndroid, appAuthIos, ktor), android).list()

        assertEquals(listOf("AppAuth for Android", "Ktor"), libraries.map { it.name })
    }

    @Test
    fun iosListsTheLibrariesOfTheIosBuildWithItsNativeDependencies() = runTest {
        val libraries = repository(librariesJson(appAuthAndroid, appAuthIos, ktor), ios).list()

        assertEquals(listOf("AppAuth for iOS", "Ktor"), libraries.map { it.name })
        val appAuth = libraries.first()
        assertEquals("3.0.0" to APACHE_NAME, appAuth.version to appAuth.licenseName)
    }

    @Test
    fun aLibraryThatTheBuildTaggedWithNoTargetIsNotListed() = runTest {
        val list = librariesJson(ktor, libraryJson("com.google.devtools.ksp:symbol-processing", "KSP", targets = emptyList()))

        assertEquals(listOf("Ktor"), repository(list).list().map { it.name })
    }

    @Test
    fun oneLibraryIsFoundByItsIdentifier() = runTest {
        val repository = repository(librariesJson(appAuthAndroid, ktor))

        assertEquals("Ktor", assertIs<Result.Success<Library>>(repository.library("io.ktor:ktor-client-core")).data.name)
        assertEquals(Result.Error(LibraryError.NotFound), repository.library("swiftpm:AppAuth-iOS"))
    }

    @Test
    fun theFileIsReadOnce() = runTest {
        val repository = repository(librariesJson(ktor))

        repository.list()
        repository.library("io.ktor:ktor-client-core")
        repository.list()

        assertEquals(1, reads)
    }

    @Test
    fun aFileThatCannotBeReadIsAnErrorAndIsReadAgainAtTheNextCall() = runTest {
        var fail = true
        val repository = DefaultLibraryRepository(
            readList = { if (fail) error("missing file") else librariesJson(ktor) },
            targets = android,
            dispatcher = StandardTestDispatcher(testScheduler),
        )

        assertEquals(Result.Error(LibraryError.Unreadable), repository.libraries())
        assertEquals(Result.Error(LibraryError.Unreadable), repository.library("io.ktor:ktor-client-core"))

        fail = false
        assertEquals(listOf("Ktor"), repository.list().map { it.name })
    }

    @Test
    fun aFileThatIsNotAListOfLibrariesListsNoLibrary() = runTest {
        // The parser of AboutLibraries gives an empty list for such a file on a device, and fails on
        // the Android host, where it cannot log.
        listOf("not json", """{"libraries":[{"name":"No identifier"}]}""").forEach { file ->
            val answer = repository(file).libraries()
            assertTrue(answer == Result.Error(LibraryError.Unreadable) || answer == Result.Success(emptyList<Library>()), "$file: $answer")
        }
    }

    @Test
    fun aLibraryWhoseLicenceIsNotInTheFileIsListedWithoutALicence() = runTest {
        val library = repository(librariesJson(libraryJson("example:lib", "Lib", licenses = listOf("Unknown-1.0")))).list().single()

        assertNull(library.licenseName)
        assertNull(library.licenseText)
    }

    @Test
    fun aFileWithoutLibrariesGivesAnEmptyList() = runTest {
        assertEquals(emptyList(), repository(librariesJson()).list())
    }
}
