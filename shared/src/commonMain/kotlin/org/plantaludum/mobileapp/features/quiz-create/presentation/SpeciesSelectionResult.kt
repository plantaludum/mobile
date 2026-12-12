package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import kotlinx.serialization.json.Json
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies

/**
 * Hands the species screen's selection back to the creation form through the saved state of the
 * form's navigation entry. The value is a JSON string because the saved state only keeps
 * Bundle-safe types, and a saved state, unlike a shared object, survives process death between
 * the two screens. The form removes the key once it has read it, so a selection is added once.
 */
object SpeciesSelectionResult {
    const val KEY = "quiz-create.species-selection"

    fun encode(species: List<DraftSpecies>): String = Json.encodeToString(species)

    /** Null for a value this version cannot read, which then adds nothing. */
    fun decode(value: String): List<DraftSpecies>? = runCatching { Json.decodeFromString<List<DraftSpecies>>(value) }.getOrNull()
}
