package org.plantaludum.mobileapp.features.explore.presentation.feed.components

import org.plantaludum.mobileapp.features.explore.domain.Quiz

/**
 * What follows the plant count on a quiz card's metadata row (EXP-02C). Exactly one of the three,
 * by construction: the author line and the "Official" badge are mutually exclusive.
 */
sealed interface QuizCardTrailing {
    /** Official (EDITORIAL) quiz: the BadgeCheck icon alone, no name (Q5=B). */
    data object Official : QuizCardTrailing

    /** Community quiz whose author name is known: icon + raw name (Q6=A). */
    data class Author(val name: String) : QuizCardTrailing

    /** Unknown author, or nothing to show: the plant count stays alone. */
    data object None : QuizCardTrailing
}

/** The badge wins over any name (an official quiz never shows an author line). */
fun Quiz.toCardTrailing(): QuizCardTrailing = when {
    isOfficial -> QuizCardTrailing.Official
    !authorName.isNullOrBlank() -> QuizCardTrailing.Author(authorName)
    else -> QuizCardTrailing.None
}
