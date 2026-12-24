package org.plantaludum.mobileapp

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Reads the three `strings.xml` from the sources. On the host only: the files are not reachable
 * from a device, and one platform is enough for a check of the sources.
 */
class StringResourcesTest {

    private val entry = Regex("""<(string|plurals) name="([^"]+)"""")

    private fun file(directory: String) = File("src/commonMain/composeResources/$directory/strings.xml").readText()

    private fun keys(directory: String): List<String> = entry.findAll(file(directory)).map { "${it.groupValues[1]} ${it.groupValues[2]}" }.toList()

    @Test
    fun theThreeFilesHoldTheSameKeys() {
        val default = keys("values")
        assertTrue(default.size > 100, "keys read: ${default.size}")
        assertEquals(default.size, default.toSet().size, "a key is declared twice")
        listOf("values-en", "values-fr").forEach { directory ->
            val other = keys(directory).toSet()
            assertEquals(emptySet(), default.toSet() - other, "missing in $directory")
            assertEquals(emptySet(), other - default.toSet(), "only in $directory")
        }
    }

    @Test
    fun theSpeciesFigureOfTheProfileIsGone() {
        listOf("values", "values-en", "values-fr").forEach { assertTrue("profile_species" !in file(it), it) }
    }

    @Test
    fun theQuizzesAndTheGameHistoryReadAsTheSpecSaysInFrenchAndInEnglish() {
        val french = file("values-fr")
        listOf(
            ">Mes quiz<", ">Mes quiz · %1\$d<", ">Historique des parties<", ">Quiz indisponible<", ">Cette semaine<", ">Plus tôt en %1\$s<",
            ">Tous<", ">Tous · %1\$d<", ">Publics<", ">Privés<", ">Non listés<", ">Public<", ">Privé<", ">Non listé<", ">Amis<",
            ">Créer un quiz<", ">Explorer les quiz<",
        ).forEach { assertTrue(it in french, "values-fr: $it") }
        listOf("values", "values-en").forEach { directory ->
            val english = file(directory)
            listOf(
                ">My quizzes<", ">My quizzes · %1\$d<", ">Game history<", ">Quiz unavailable<", ">This week<", ">Earlier in %1\$s<",
                ">All<", ">All · %1\$d<", ">Public<", ">Private<", ">Unlisted<", ">Friends<", ">Create a quiz<", ">Explore quizzes<",
            ).forEach { assertTrue(it in english, "$directory: $it") }
        }
    }

    @Test
    fun theProfileReadsAsTheSpecSaysInFrenchAndInEnglish() {
        val french = file("values-fr")
        listOf(
            ">Membre depuis aujourd’hui<", ">Membre depuis %1\$d semaines<", ">Membre depuis %1\$d mois<", ">Membre depuis %1\$d ans<",
            ">Membre depuis<", ">Cette semaine<", ">Aucune partie<", ">Parties terminées<", ">Réessayer<",
        ).forEach { assertTrue(it in french, "values-fr: $it") }
        listOf("values", "values-en").forEach { directory ->
            val english = file(directory)
            listOf(
                ">Member since today<", ">Member since %1\$d weeks<", ">Member since %1\$d months<", ">Member since %1\$d years<",
                ">Member since<", ">This week<", ">No game<", ">Finished games<", ">Retry<",
            ).forEach { assertTrue(it in english, "$directory: $it") }
        }
    }
}
