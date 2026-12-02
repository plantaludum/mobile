package org.plantaludum.mobileapp.features.explore.domain

/** Origin filter, single choice. `MINE` is only offered to a signed-in user with a subject. */
enum class QuizOrigin {
    ALL,
    OFFICIAL,
    COMMUNITY,
    MINE,
}

/** Sort order, single choice. Each value carries its own direction (descending). */
enum class QuizSort {
    NEWEST,
    RELEVANCE,
    POPULAR,
    PLANT_COUNT,
}

/** Tab owning a set of filters: each tab has its own defaults and sort options. */
enum class QuizTab {
    EXPLORE,
    SEARCH,
}

/**
 * Origin + sort chosen on one tab.
 *
 * A filter set is "active" when it differs from the tab default; [activeCount] is the badge
 * number and the source of truth for the "Reset" action (FR-006/FR-007).
 */
data class QuizFilters(
    val origin: QuizOrigin,
    val sort: QuizSort,
) {
    /** Number of choices that differ from [default]: 0..2. */
    fun activeCount(default: QuizFilters): Int =
        (if (origin != QuizOrigin.ALL) 1 else 0) + (if (sort != default.sort) 1 else 0)

    fun isActive(default: QuizFilters): Boolean = activeCount(default) > 0

    val isOriginDefault: Boolean get() = origin == QuizOrigin.ALL

    companion object {
        /** Explorer opens on the unchanged EXP-01 feed: all origins, newest first. */
        val ExploreDefault = QuizFilters(QuizOrigin.ALL, QuizSort.NEWEST)

        /** Search keeps its EXP-02A semantics: relevance until the user picks a sort. */
        val SearchDefault = QuizFilters(QuizOrigin.ALL, QuizSort.RELEVANCE)

        fun defaultsFor(tab: QuizTab): QuizFilters = when (tab) {
            QuizTab.EXPLORE -> ExploreDefault
            QuizTab.SEARCH -> SearchDefault
        }

        /** Origins offered by the sheet: `MINE` only when the caller can be identified. */
        fun availableOrigins(canFilterMine: Boolean): List<QuizOrigin> = buildList {
            add(QuizOrigin.ALL)
            add(QuizOrigin.OFFICIAL)
            add(QuizOrigin.COMMUNITY)
            if (canFilterMine) add(QuizOrigin.MINE)
        }

        /** Sorts offered by the sheet: Explorer has no relevance (there is no term). */
        fun availableSorts(tab: QuizTab): List<QuizSort> = when (tab) {
            QuizTab.EXPLORE -> listOf(QuizSort.NEWEST, QuizSort.POPULAR, QuizSort.PLANT_COUNT)
            QuizTab.SEARCH -> listOf(
                QuizSort.RELEVANCE,
                QuizSort.NEWEST,
                QuizSort.POPULAR,
                QuizSort.PLANT_COUNT,
            )
        }
    }
}
