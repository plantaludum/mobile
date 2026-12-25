package org.plantaludum.mobileapp.features.credits.data

import com.mikepenz.aboutlibraries.Libs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.domain.Library
import com.mikepenz.aboutlibraries.entity.Library as ExportedLibrary
import org.plantaludum.mobileapp.features.credits.domain.LibraryError
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository

/**
 * Reads the list that the AboutLibraries Gradle plugin exports when the app is built, with the
 * parser of AboutLibraries. [readList]
 * gives the content of that file, and [targets] are the Kotlin targets of the running platform:
 * a library is kept when the build tagged it with one of them.
 */
class DefaultLibraryRepository(
    private val readList: suspend () -> String,
    private val targets: Set<String>,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : LibraryRepository {

    private val mutex = Mutex()
    private var cached: List<Library>? = null

    override suspend fun libraries(): Result<List<Library>, LibraryError> = mutex.withLock {
        cached?.let { return@withLock Result.Success(it) }
        try {
            val libraries = withContext(dispatcher) { parse(readList()) }
            cached = libraries
            Result.Success(libraries)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            Result.Error(LibraryError.Unreadable)
        }
    }

    override suspend fun library(id: String): Result<Library, LibraryError> = when (val all = libraries()) {
        is Result.Error -> all
        is Result.Success -> all.data.firstOrNull { it.id == id }?.let { Result.Success(it) } ?: Result.Error(LibraryError.NotFound)
    }

    private fun parse(list: String): List<Library> =
        Libs.Builder().withJson(list).build().libraries
            .filter { library -> library.targets.any { it in targets } }
            .map { it.toLibrary() }
            // The identifier settles the order of two libraries that share a name.
            .sortedWith(compareBy<Library> { it.name.lowercase() }.thenBy { it.id })

    private fun ExportedLibrary.toLibrary(): Library {
        val licenses = licenses.sortedBy { it.name.lowercase() }
        return Library(
            id = uniqueId,
            name = name.takeIf { it.isNotBlank() } ?: uniqueId,
            version = artifactVersion?.takeIf { it.isNotBlank() },
            licenseName = licenses.mapNotNull { it.name.takeIf(String::isNotBlank) }.joinToString(", ").ifEmpty { null },
            licenseText = licenses.mapNotNull { it.licenseContent?.trim()?.takeIf(String::isNotEmpty) }.joinToString("\n\n").ifEmpty { null },
            website = website?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") },
        )
    }
}
