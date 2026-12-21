package org.plantaludum.mobileapp.integration.harness

import androidx.room.Room
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.PlantaludumDatabaseConstructor

internal actual fun testDatabaseBuilder() = Room.inMemoryDatabaseBuilder<PlantaludumDatabase>(
    factory = { PlantaludumDatabaseConstructor.initialize() },
)
