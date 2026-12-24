package org.plantaludum.mobileapp.core.analytics

import org.koin.dsl.koinApplication
import org.plantaludum.mobileapp.core.analytics.di.analyticsModule
import kotlin.test.Test
import kotlin.test.assertNotNull

class AnalyticsModuleTest {
    // The module and the consent module it includes are top-level values of one file: declared
    // in the wrong order, the app fails when it starts, and no other test loads this module.
    @Test
    fun theAnalyticsModuleLoadsWithTheConsent() {
        val application = koinApplication(createEagerInstances = false) { modules(analyticsModule) }
        try {
            assertNotNull(application.koin.get<SessionEvents>())
        } finally {
            application.close()
        }
    }
}
