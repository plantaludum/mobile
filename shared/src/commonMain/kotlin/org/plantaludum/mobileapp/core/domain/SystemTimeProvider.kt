package org.plantaludum.mobileapp.core.domain

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** [TimeProvider] backed by the system clock (production default). */
@OptIn(ExperimentalTime::class)
object SystemTimeProvider : TimeProvider {
    override fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
}
