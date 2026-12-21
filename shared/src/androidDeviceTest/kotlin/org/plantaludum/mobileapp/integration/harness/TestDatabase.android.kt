package org.plantaludum.mobileapp.integration.harness

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase

internal actual fun testDatabaseBuilder() = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
    InstrumentationRegistry.getInstrumentation().targetContext,
)
