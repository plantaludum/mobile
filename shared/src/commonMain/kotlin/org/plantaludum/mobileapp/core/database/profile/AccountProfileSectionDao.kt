package org.plantaludum.mobileapp.core.database.profile

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountProfileSectionDao {

    @Query("SELECT * FROM account_profile_section WHERE subject = :subject AND section = :section")
    fun observe(subject: String, section: String): Flow<AccountProfileSectionEntity?>

    @Upsert
    suspend fun upsert(row: AccountProfileSectionEntity)
}
