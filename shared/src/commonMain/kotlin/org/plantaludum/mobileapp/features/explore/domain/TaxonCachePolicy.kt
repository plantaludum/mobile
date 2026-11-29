package org.plantaludum.mobileapp.features.explore.domain

/**
 * Bounds of the long-lived taxon cache.
 *
 * Both values are configurable (NQ2=A / NQ3=C): 30 days is the freshness window, 1000
 * entries the LRU bound. Override in the DI module (or a test) to change either.
 */
data class TaxonCachePolicy(
    val ttlMillis: Long = THIRTY_DAYS_MILLIS,
    val maxEntries: Int = 1000,
) {
    init {
        require(ttlMillis >= 0) { "ttlMillis must be >= 0" }
        require(maxEntries > 0) { "maxEntries must be > 0" }
    }

    companion object {
        const val THIRTY_DAYS_MILLIS: Long = 30L * 24 * 60 * 60 * 1000
    }
}
