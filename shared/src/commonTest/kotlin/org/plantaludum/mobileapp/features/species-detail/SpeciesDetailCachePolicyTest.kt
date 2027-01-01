package org.plantaludum.mobileapp.features.`species-detail`

import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailCachePolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpeciesDetailCachePolicyTest {

    private val day = 24L * 60 * 60 * 1000

    @Test
    fun theDefaultsAre30DaysAnd200Species() {
        val policy = SpeciesDetailCachePolicy()

        assertEquals(30 * day, policy.ttlMillis)
        assertEquals(200, policy.maxEntries)
    }

    @Test
    fun aCopyIsFreshFor30DaysAndNoLonger() {
        val policy = SpeciesDetailCachePolicy()
        val now = 100 * day

        assertTrue(policy.isFresh(cachedAt = now - day, now = now))
        assertTrue(policy.isFresh(cachedAt = now - 30 * day, now = now))
        assertFalse(policy.isFresh(cachedAt = now - 30 * day - 1, now = now))
        assertFalse(policy.isFresh(cachedAt = now - 40 * day, now = now))
    }

    @Test
    fun boundsThatMakeNoSenseAreRefused() {
        assertFailsWith<IllegalArgumentException> { SpeciesDetailCachePolicy(ttlMillis = -1) }
        assertFailsWith<IllegalArgumentException> { SpeciesDetailCachePolicy(maxEntries = 0) }
    }
}
