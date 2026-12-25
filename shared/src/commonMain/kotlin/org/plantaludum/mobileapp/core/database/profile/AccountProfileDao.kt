package org.plantaludum.mobileapp.core.database.profile

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountProfileDao {

    @Query("SELECT * FROM account_profile WHERE subject = :subject")
    fun observe(subject: String): Flow<AccountProfileEntity?>

    /** The avatar address kept for [subject]; null when no row is kept or the row has none. */
    @Query("SELECT avatarUrl FROM account_profile WHERE subject = :subject")
    fun observeAvatarUrl(subject: String): Flow<String?>

    @Upsert
    suspend fun upsert(profile: AccountProfileEntity)
}
