package org.plantaludum.mobileapp.features.`quiz-play`.domain

import kotlin.random.Random

/** Answers of a question, the right one included, when the quiz has enough species. */
const val MAX_ANSWERS = 5

/**
 * Draws a game: the plants, the photos of each question, the order of the questions and their
 * answers. Returns null when the quiz has fewer than [MIN_PLANTS] plants with a photo.
 *
 * Every draw comes from [random], so that a seed gives the same game again.
 */
fun generateQuestions(quiz: PlayableQuiz, rules: GameRules, random: Random): List<Question>? {
    val playable = quiz.playablePlants
    if (playable.size < MIN_PLANTS) return null
    val drawn = playable.shuffled(random).take(rules.plantsPlayed(playable.size))
    val photosByPlant = drawn.associateWith { it.photos.sharedInQuestions(rules.photosPerQuestion, random).toMutableList() }
    return orderWithoutNeighbours(photosByPlant.mapValues { it.value.size }, random).map { plant ->
        val wrong = quiz.plants.filter { it.taxonId != plant.taxonId }.shuffled(random).take(MAX_ANSWERS - 1)
        val answers = (wrong + plant).shuffled(random).toAnswers(rules.names)
        Question(
            plant = plant,
            label = answers.first { it.taxonId == plant.taxonId }.label,
            photos = photosByPlant.getValue(plant).removeAt(0),
            answers = answers,
        )
    }
}

/**
 * Shares the photos of one plant between its questions, without repeating any. A plant with one
 * photo gives one question. Otherwise it gives two, and the first takes the larger half when the
 * photos are too few for [photosPerQuestion] in each. The two questions come out in a random order.
 */
internal fun List<PlantPhoto>.sharedInQuestions(photosPerQuestion: Int, random: Random): List<List<PlantPhoto>> {
    if (size == 1) return listOf(this)
    val shuffled = shuffled(random)
    val first = minOf(photosPerQuestion, (size + 1) / 2)
    val second = minOf(photosPerQuestion, size / 2)
    return listOf(shuffled.take(first), shuffled.drop(first).take(second)).shuffled(random)
}

/**
 * Orders the questions so that two in a row are never about the same plant. [questionCounts] gives
 * the number of questions of each plant.
 *
 * Each step draws among the plants whose choice still leaves a valid order for the rest. This takes
 * a bounded time, unlike shuffling until the order is valid. An order always exists with at least
 * [MIN_PLANTS] plants and at most two questions each.
 */
internal fun <T> orderWithoutNeighbours(questionCounts: Map<T, Int>, random: Random): List<T> {
    val remaining = questionCounts.toMutableMap()
    val order = ArrayList<T>(questionCounts.values.sum())
    var previous: T? = null
    while (remaining.values.sum() > 0) {
        val candidates = remaining.keys.filter { plant ->
            plant != previous && remaining.getValue(plant) > 0 && canBeOrdered(remaining, taken = plant)
        }
        val next = candidates.random(random)
        remaining[next] = remaining.getValue(next) - 1
        order += next
        previous = next
    }
    return order
}

/**
 * Whether the questions left after [taken] can still be ordered without neighbours, starting with
 * another plant than [taken]. The plant with the most questions left decides: it cannot have more
 * than half of them rounded up, and when it has exactly that on an odd total it must come first.
 */
private fun <T> canBeOrdered(remaining: Map<T, Int>, taken: T): Boolean {
    val counts = remaining.mapValues { (plant, count) -> if (plant == taken) count - 1 else count }
    val total = counts.values.sum()
    val (largest, largestCount) = counts.maxBy { it.value }
    if (largestCount > (total + 1) / 2) return false
    val mustComeFirst = total % 2 == 1 && largestCount == (total + 1) / 2
    return !(mustComeFirst && largest == taken)
}
