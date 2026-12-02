package org.plantaludum.mobileapp.features.explore

import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import org.plantaludum.mobileapp.features.explore.domain.QuizTab
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuizFiltersTest {

    @Test
    fun defaultsAreDistinctPerTab() {
        assertEquals(QuizFilters(QuizOrigin.ALL, QuizSort.NEWEST), QuizFilters.ExploreDefault)
        assertEquals(QuizFilters(QuizOrigin.ALL, QuizSort.RELEVANCE), QuizFilters.SearchDefault)
        assertEquals(QuizFilters.ExploreDefault, QuizFilters.defaultsFor(QuizTab.EXPLORE))
        assertEquals(QuizFilters.SearchDefault, QuizFilters.defaultsFor(QuizTab.SEARCH))
    }

    @Test
    fun defaultFiltersAreNotActiveOnEitherTab() {
        assertFalse(QuizFilters.ExploreDefault.isActive(QuizFilters.ExploreDefault))
        assertFalse(QuizFilters.SearchDefault.isActive(QuizFilters.SearchDefault))
        assertEquals(0, QuizFilters.ExploreDefault.activeCount(QuizFilters.ExploreDefault))
        assertEquals(0, QuizFilters.SearchDefault.activeCount(QuizFilters.SearchDefault))
    }

    @Test
    fun activeCountCountsOriginAndSortSeparately() {
        val official = QuizFilters.ExploreDefault.copy(origin = QuizOrigin.OFFICIAL)
        assertEquals(1, official.activeCount(QuizFilters.ExploreDefault))

        val popular = QuizFilters.ExploreDefault.copy(sort = QuizSort.POPULAR)
        assertEquals(1, popular.activeCount(QuizFilters.ExploreDefault))

        val both = QuizFilters(QuizOrigin.COMMUNITY, QuizSort.PLANT_COUNT)
        assertEquals(2, both.activeCount(QuizFilters.ExploreDefault))
        assertTrue(both.isActive(QuizFilters.ExploreDefault))
    }

    @Test
    fun sortActivityIsMeasuredAgainstTheTabDefault() {
        // Relevance is the Search default, so it is not an active choice there...
        val relevance = QuizFilters(QuizOrigin.ALL, QuizSort.RELEVANCE)
        assertEquals(0, relevance.activeCount(QuizFilters.SearchDefault))
        // ...while it is not offered on Explorer at all; if it were held it would count as active.
        assertEquals(1, relevance.activeCount(QuizFilters.ExploreDefault))
    }

    @Test
    fun mineIsOfferedOnlyToAnIdentifiableUser() {
        assertEquals(
            listOf(QuizOrigin.ALL, QuizOrigin.OFFICIAL, QuizOrigin.COMMUNITY),
            QuizFilters.availableOrigins(canFilterMine = false),
        )
        assertEquals(
            listOf(QuizOrigin.ALL, QuizOrigin.OFFICIAL, QuizOrigin.COMMUNITY, QuizOrigin.MINE),
            QuizFilters.availableOrigins(canFilterMine = true),
        )
    }

    @Test
    fun eachTabExposesOnlyItsAuthorizedSorts() {
        assertEquals(
            listOf(QuizSort.NEWEST, QuizSort.POPULAR, QuizSort.PLANT_COUNT),
            QuizFilters.availableSorts(QuizTab.EXPLORE),
            "Explorer has no term, so no relevance",
        )
        assertEquals(
            listOf(QuizSort.RELEVANCE, QuizSort.NEWEST, QuizSort.POPULAR, QuizSort.PLANT_COUNT),
            QuizFilters.availableSorts(QuizTab.SEARCH),
        )
        // Never offered in v1 (FR-017).
        QuizTab.entries.forEach { tab ->
            val sorts = QuizFilters.availableSorts(tab)
            assertFalse(sorts.any { it.name == "OLDEST" || it.name == "ALPHABETICAL" })
        }
    }
}
