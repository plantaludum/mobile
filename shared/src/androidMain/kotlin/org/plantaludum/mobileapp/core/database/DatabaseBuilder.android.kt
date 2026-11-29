package org.plantaludum.mobileapp.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<PlantaludumDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("plantaludum.db")
    return Room.databaseBuilder<PlantaludumDatabase>(appContext, dbFile.absolutePath)
}
