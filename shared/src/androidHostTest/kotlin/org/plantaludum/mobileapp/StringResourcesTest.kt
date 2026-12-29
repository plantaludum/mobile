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

    @Test
    fun theCreditsReadAsTheSpecSaysInFrenchAndInEnglish() {
        val french = file("values-fr")
        listOf(
            ">Crédits<", ">Crédits photo et licences<", ">Bibliothèques<", ">Remerciements<",
            ">Le code de Plantaludum a été écrit par des modèles de langage, sous direction et relecture humaines.<",
            "name=\"settings_credits_line\">Photos, bibliothèques et remerciements<",
        ).forEach { assertTrue(it in french, "values-fr: $it") }
        listOf("values", "values-en").forEach { directory ->
            val english = file(directory)
            listOf(
                ">Credits<", ">Photo credits and licences<", ">Libraries<", ">Acknowledgements<",
                ">Plantaludum's code was written by language models, under human direction and review.<",
                "name=\"settings_credits_line\">Photos, libraries and acknowledgements<",
            ).forEach { assertTrue(it in english, "$directory: $it") }
        }
    }

    @Test
    fun thePhotoCreditsReadAsTheSpecSaysInFrenchAndInEnglish() {
        val french = file("values-fr")
        listOf(
            ">Sources des photos<", "name=\"profile_retry\">Réessayer<",
            "CC0, CC BY, CC BY-NC, CC BY-SA ou CC BY-NC-SA", ">L’auteur et la licence de chaque photo sont affichés avec la photo.<",
            ">Aucune source n’est encore disponible.<", ">Jeu de données GBIF %1\$s<",
        ).forEach { assertTrue(it in french, "values-fr: $it") }
        listOf("values", "values-en").forEach { directory ->
            val english = file(directory)
            listOf(
                ">Photo sources<", "name=\"profile_retry\">Retry<",
                "CC0, CC BY, CC BY-NC, CC BY-SA or CC BY-NC-SA", ">The author and the licence of each photo are shown with the photo.<",
                ">No source is available yet.<", ">GBIF dataset %1\$s<",
            ).forEach { assertTrue(it in english, "$directory: $it") }
        }
    }

    @Test
    fun theAppearanceReadsAsTheSpecSaysInFrenchAndInEnglish() {
        val french = file("values-fr")
        listOf(">Apparence<", ">Thème du système<", ">Thème clair<", ">Thème sombre<").forEach { assertTrue(it in french, "values-fr: $it") }
        listOf("values", "values-en").forEach { directory ->
            val english = file(directory)
            listOf(">Appearance<", ">System theme<", ">Light theme<", ">Dark theme<").forEach { assertTrue(it in english, "$directory: $it") }
        }
    }

    @Test
    fun theSpeciesNamesReadAsTheSpecSaysInFrenchAndInEnglish() {
        val french = file("values-fr")
        listOf(
            ">Noms des espèces<", ">Les deux<", ">Noms communs<", ">Noms scientifiques<", ">Nom commun et nom scientifique<",
            ">Le nom scientifique est affiché quand une espèce n’a pas de nom commun<", ">Nom scientifique uniquement<",
        ).forEach { assertTrue(it in french, "values-fr: $it") }
        listOf("values", "values-en").forEach { directory ->
            val english = file(directory)
            listOf(
                ">Species names<", ">Both<", ">Common names<", ">Scientific names<", ">Common name and scientific name<",
                ">The scientific name is shown when a species has no common name<", ">Scientific name only<",
            ).forEach { assertTrue(it in english, "$directory: $it") }
        }
    }

    @Test
    fun theStatementOfTheCreditsNamesNobody() {
        listOf("values", "values-en", "values-fr").forEach { directory ->
            val statement = Regex("""name="credits_statement">([^<]*)<""").find(file(directory))!!.groupValues[1]
            assertTrue(statement.startsWith("Plantaludum") || statement.startsWith("Le code de Plantaludum"), "$directory: $statement")
        }
    }
}
