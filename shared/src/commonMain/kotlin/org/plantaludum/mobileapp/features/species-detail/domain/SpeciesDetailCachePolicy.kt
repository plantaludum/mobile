package org.plantaludum.mobileapp.features.`species-detail`.domain

/**
 * Bounds of the copies of species details kept on the device: a copy is shown for [ttlMillis]
 * after it was written, and at most [maxEntries] species are kept, the least recently opened
 * leaving first. Override in the DI module or in a test to change either.
 */
data class SpeciesDetailCachePolicy(
    val ttlMillis: Long = THIRTY_DAYS_MILLIS,
    val maxEntries: Int = 200,
) {
    init {
        require(ttlMillis >= 0) { "ttlMillis must be >= 0" }
        require(maxEntries > 0) { "maxEntries must be > 0" }
    }

    /** True when a copy written at [cachedAt] can still be shown at [now], both in epoch milliseconds. */
    fun isFresh(cachedAt: Long, now: Long): Boolean = now - cachedAt <= ttlMillis

    companion object {
        const val THIRTY_DAYS_MILLIS: Long = 30L * 24 * 60 * 60 * 1000
    }
}
