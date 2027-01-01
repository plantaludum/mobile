package org.plantaludum.mobileapp.core.database.di

import org.koin.dsl.module
import org.plantaludum.mobileapp.core.database.PlantaludumDatabase
import org.plantaludum.mobileapp.core.database.getRoomDatabase

// The RoomDatabase.Builder is provided per-platform in platformModule (needs Context on Android).
val databaseModule = module {
    single { getRoomDatabase(get()) }
    single { get<PlantaludumDatabase>().quizDao() }
    single { get<PlantaludumDatabase>().cacheMaintenanceDao() }
    single { get<PlantaludumDatabase>().deviceMaintenanceDao() }
    single { get<PlantaludumDatabase>().favoriteDao() }
    single { get<PlantaludumDatabase>().quizGameDao() }
    single { get<PlantaludumDatabase>().quizGameSyncDao() }
    single { get<PlantaludumDatabase>().seenPhotoDao() }
    single { get<PlantaludumDatabase>().accountProfileDao() }
    single { get<PlantaludumDatabase>().accountProfileSectionDao() }
    single { get<PlantaludumDatabase>().speciesDetailDao() }
}
