package org.plantaludum.mobileapp.features.explore.data.local

import org.plantaludum.mobileapp.core.database.quiz.QuizDao
import org.plantaludum.mobileapp.core.database.quiz.TaxonEntity
import org.plantaludum.mobileapp.core.domain.SystemTimeProvider
import org.plantaludum.mobileapp.core.domain.TimeProvider
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.TaxonCachePolicy
import org.plantaludum.mobileapp.features.explore.domain.TaxonMetadata

class RoomQuizLocalDataSource(
    private val quizDao: QuizDao,
    private val timeProvider: TimeProvider = SystemTimeProvider,
) : QuizLocalDataSource {

    override suspend fun getCachedQuizzes(): List<Quiz> {
        val rows = quizDao.getQuizzesWithTaxons()
        // Serving the cache is an access: keep LRU order truthful.
        val taxonIds = rows.flatMap { row -> row.taxons.map { it.taxonId } }.distinct()
        if (taxonIds.isNotEmpty()) quizDao.touchTaxons(taxonIds, timeProvider.nowMillis())
        return rows.map { it.toQuiz() }
    }

    override suspend fun getTaxons(taxonIds: List<String>): List<TaxonMetadata> =
        if (taxonIds.isEmpty()) emptyList()
        else quizDao.getTaxons(taxonIds).map { it.toTaxonMetadata() }

    override suspend fun replaceFeed(
        quizzes: List<Quiz>,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy,
    ) {
        val rows = quizzes.toCache(now)
        quizDao.replaceFeed(rows.quizzes, taxons.map { it.toEntity(now) }, rows.crossRefs)
        boundTaxons(policy)
    }

    override suspend fun addFeedPage(
        quizzes: List<Quiz>,
        firstPosition: Int,
        taxons: List<TaxonMetadata>,
        now: Long,
        policy: TaxonCachePolicy,
    ) {
        val rows = quizzes.toCache(now, firstPosition)
        quizDao.addToFeed(rows.quizzes, taxons.map { it.toEntity(now) }, rows.crossRefs)
        boundTaxons(policy)
    }

    private suspend fun boundTaxons(policy: TaxonCachePolicy) {
        val overflow = quizDao.countTaxons() - policy.maxEntries
        if (overflow > 0) quizDao.deleteLeastRecentlyUsedTaxons(overflow)
    }
}

private fun TaxonMetadata.toEntity(now: Long) = TaxonEntity(
    taxonId = taxonId,
    scientificName = scientificName,
    commonName = null,
    vernacularName = vernacularName,
    vernacularLanguage = vernacularLanguage,
    imageUrl = imageUrl,
    imageAttributionText = attributionText,
    imageLicenseType = licenseType,
    classificationJson = classificationJson,
    metadataJson = metadataJson,
    cachedAt = cachedAt,
    lastAccessedAt = now,
)
