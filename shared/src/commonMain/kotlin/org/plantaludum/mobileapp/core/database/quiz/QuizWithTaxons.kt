package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class QuizWithTaxons(
    @Embedded val quiz: QuizEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taxonId",
        associateBy = Junction(
            value = QuizTaxonCrossRef::class,
            parentColumn = "quizId",
            entityColumn = "taxonId",
        ),
    )
    val taxons: List<TaxonEntity>,
)
