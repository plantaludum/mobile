package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.label
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toAnswers
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameAnswersTest {

    private val seeds = 0 until 100

    private fun rules(plants: Int, names: NameDisplay = NameDisplay.BOTH) =
        GameRules(plantCount = plants, photosPerQuestion = 2, names = names, timeLimited = false)

    private fun questions(quiz: PlayableQuiz, rules: GameRules, seed: Int) = generateQuestions(quiz, rules, Random(seed))!!

    @Test
    fun aQuizOfFourPlantsProposesTheFourPlants() {
        val quiz = playableQuiz(2, 2, 2, 2)
        for (seed in seeds) questions(quiz, rules(4), seed).forEach { question ->
            assertEquals(setOf("1", "2", "3", "4"), question.answers.map { it.taxonId }.toSet())
            assertEquals(4, question.answers.size)
        }
    }

    @Test
    fun aQuizOfFivePlantsOrMoreProposesFiveAnswersWithASingleRightOne() {
        for (quiz in listOf(playableQuiz(2, 2, 2, 2, 2), playableQuiz(*IntArray(10) { 2 }))) {
            for (seed in seeds) questions(quiz, rules(4), seed).forEach { question ->
                assertEquals(5, question.answers.size)
                assertEquals(5, question.answers.map { it.taxonId }.toSet().size)
                assertEquals(1, question.answers.count { it.taxonId == question.plant.taxonId })
            }
        }
    }

    @Test
    fun wrongAnswersIncludePlantsThatAreNotPlayed() {
        val quiz = playableQuiz(*IntArray(10) { 2 })
        val seen = seeds.any { seed ->
            val questions = questions(quiz, rules(4), seed)
            val played = questions.map { it.plant.taxonId }.toSet()
            questions.any { question -> question.answers.any { it.taxonId !in played } }
        }
        assertTrue(seen)
    }

    @Test
    fun wrongAnswersIncludePlantsWithoutAPhoto() {
        val quiz = playableQuiz(2, 2, 2, 2, 0)
        for (seed in seeds) questions(quiz, rules(4), seed).forEach { question ->
            assertTrue(question.answers.any { it.taxonId == "5" })
        }
    }

    @Test
    fun theOrderOfTheAnswersChangesBetweenQuestions() {
        val quiz = playableQuiz(2, 2, 2, 2)
        val orders = questions(quiz, rules(4), seed = 1).map { question -> question.answers.map { it.taxonId } }
        assertTrue(orders.toSet().size > 1)
    }

    @Test
    fun theRightAnswerIsNotAlwaysAtTheSamePlace() {
        val quiz = playableQuiz(2, 2, 2, 2, 2)
        val places = seeds.flatMap { seed -> questions(quiz, rules(5), seed).map { q -> q.answers.indexOfFirst { it.taxonId == q.plant.taxonId } } }
        assertEquals(setOf(0, 1, 2, 3, 4), places.toSet())
    }

    @Test
    fun theLabelFollowsTheNamesSetting() {
        val plant = plant(1, scientific = "Calendula officinalis", common = "Souci")
        assertEquals(PlantLabel("1", "Souci", "Calendula officinalis"), plant.label(NameDisplay.BOTH))
        assertEquals(PlantLabel("1", "Souci", null), plant.label(NameDisplay.COMMON))
        assertEquals(PlantLabel("1", null, "Calendula officinalis"), plant.label(NameDisplay.SCIENTIFIC))
    }

    @Test
    fun aPlantWithoutACommonNameShowsItsScientificName() {
        for (common in listOf(null, "", "  ")) {
            val plant = plant(1, scientific = "Calendula officinalis", common = common)
            assertEquals(PlantLabel("1", null, "Calendula officinalis"), plant.label(NameDisplay.COMMON))
            assertEquals(PlantLabel("1", null, "Calendula officinalis"), plant.label(NameDisplay.BOTH))
        }
    }

    @Test
    fun aPlantWithoutAnyNameShowsItsSpeciesId() {
        val plant = plant(7, scientific = null, common = null)
        for (names in NameDisplay.entries) assertEquals("7", plant.label(names).text)
    }

    @Test
    fun aPlantWithoutAScientificNameShowsItsCommonName() {
        assertEquals("Souci", plant(1, scientific = null, common = "Souci").label(NameDisplay.SCIENTIFIC).text)
    }

    @Test
    fun aCommonNameStartsWithACapital() {
        val plant = plant(1, scientific = "Solanum triquetrum", common = "morelle du Texas")
        assertEquals("Morelle du Texas", plant.label(NameDisplay.COMMON).common)
        assertEquals("Morelle du Texas", plant.label(NameDisplay.BOTH).common)
        assertEquals("Solanum triquetrum", plant.label(NameDisplay.BOTH).scientific)
    }

    @Test
    fun twoAnswersWithTheSameCommonNameAlsoShowTheirScientificName() {
        val plants = listOf(
            plant(1, scientific = "Calendula officinalis", common = "Souci"),
            plant(2, scientific = "Calendula arvensis", common = "souci"),
            plant(3, scientific = "Bellis perennis", common = "Pâquerette"),
        )
        val labels = plants.toAnswers(NameDisplay.COMMON).map { it.label }
        assertEquals(
            listOf(
                PlantLabel("1", "Souci", "Calendula officinalis"),
                PlantLabel("2", "Souci", "Calendula arvensis"),
                PlantLabel("3", "Pâquerette", null),
            ),
            labels,
        )
    }

    @Test
    fun theLabelOfAQuestionIsTheOneOfItsRightAnswer() {
        val quiz = PlayableQuiz("q1", "Quiz", listOf(
            plant(1, common = "Souci"), plant(2, common = "Souci"), plant(3), plant(4),
        ))
        questions(quiz, rules(4, NameDisplay.COMMON), seed = 1).forEach { question ->
            assertEquals(question.answers.first { it.taxonId == question.plant.taxonId }.label, question.label)
        }
    }
}
