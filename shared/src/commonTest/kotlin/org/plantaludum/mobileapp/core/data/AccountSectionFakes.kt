package org.plantaludum.mobileapp.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionDao
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionEntity

/** The rows of `account_profile_section` in memory, with the rules of the real queries, which `iosTest` checks on Room. */
internal class FakeAccountProfileSectionDao : AccountProfileSectionDao {
    val rows = MutableStateFlow<Map<Pair<String, String>, AccountProfileSectionEntity>>(emptyMap())
    var fails = false

    fun row(subject: String, section: AccountProfileSection): AccountProfileSectionEntity? = rows.value[subject to section.name]

    override fun observe(subject: String, section: String): Flow<AccountProfileSectionEntity?> =
        rows.map { it[subject to section] }.distinctUntilChanged()

    override suspend fun upsert(row: AccountProfileSectionEntity) {
        if (fails) error("disk full")
        rows.update { it + ((row.subject to row.section) to row) }
    }
}
