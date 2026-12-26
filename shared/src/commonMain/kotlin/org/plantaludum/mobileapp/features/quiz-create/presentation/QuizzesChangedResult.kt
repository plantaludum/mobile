package org.plantaludum.mobileapp.features.`quiz-create`.presentation

/**
 * What the creation form, the edit form and a deletion leave to the screens under them, on the
 * saved state of their back stack entries. A screen that shows no quiz of the user ignores it.
 */
object QuizzesChangedResult {
    /** True once a quiz was created, edited or deleted and until the screen loaded its content again. */
    const val CHANGED = "quizzes_changed"

    /** The name of a quiz just deleted, for the message of the screen that is shown next. */
    const val DELETED_NAME = "quiz_deleted_name"
}
