package org.plantaludum.mobileapp.core.database.quiz

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

// Policy: cache. Junction quiz <-> taxon; cascades let a purged quiz/taxon drop its links.
@Entity(
    tableName = "quiz_taxon_cross_ref",
    primaryKeys = ["quizId", "taxonId"],
    foreignKeys = [
        ForeignKey(
            entity = QuizEntity::class,
            parentColumns = ["id"],
            childColumns = ["quizId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TaxonEntity::class,
            parentColumns = ["taxonId"],
            childColumns = ["taxonId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("taxonId")],
)
data class QuizTaxonCrossRef(
    val quizId: String,
    val taxonId: String,
)
