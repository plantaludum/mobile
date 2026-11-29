package org.plantaludum.mobileapp.core.domain

/**
 * Wall-clock source for cache freshness decisions.
 *
 * Injected so TTL/LRU behaviour is tested against a controlled clock instead of
 * `Clock.System`, which cannot be frozen in common tests.
 */
fun interface TimeProvider {
    fun nowMillis(): Long
}
