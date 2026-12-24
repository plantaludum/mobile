package org.plantaludum.mobileapp.core.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSection
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionDao
import org.plantaludum.mobileapp.core.database.profile.AccountProfileSectionEntity
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result

/**
 * The last content received for one [section] of the profile, kept per account in
 * `account_profile_section`. Network first, then the row kept as a best-effort fallback.
 *
 * [accountGate] is asked before the request, so that it never carries the token of another
 * account, and again before the row is written, so that an answer never lands under an account
 * that signed in meanwhile.
 *
 * [decode] may throw on a row written by another version: the row is then treated as absent, and
 * the next refresh replaces it.
 */
class AccountSectionCache<T : Any>(
    private val section: AccountProfileSection,
    private val dao: AccountProfileSectionDao,
    private val profileSource: ProfileSource,
    private val accountGate: AccountGate,
    private val calendar: Calendar,
    private val encode: (T) -> String,
    private val decode: (String) -> T,
) {

    /** The content kept for the account signed in now; null when there is none or for a guest. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<T?> = profileSource.profile
        .map { it?.subject }
        .distinctUntilChanged()
        .flatMapLatest { subject ->
            if (subject == null) flowOf(null) else dao.observe(subject, section.name).map { it?.contentOrNull() }
        }
        .distinctUntilChanged()

    /**
     * Runs [request] for the account signed in now and keeps its answer. A failure of [request]
     * is returned and leaves the row kept. Nothing is requested for a guest.
     */
    suspend fun refresh(request: suspend (subject: String) -> Result<T, DataError>): EmptyResult<DataError> {
        val subject = accountGate.currentSubject() ?: return Result.Success(Unit)
        val content = when (val answer = request(subject)) {
            is Result.Error -> return answer
            is Result.Success -> answer.data
        }
        if (accountGate.currentSubject() != subject) return Result.Success(Unit)
        return try {
            dao.upsert(AccountProfileSectionEntity(subject, section.name, encode(content), calendar.now().toEpochMilliseconds()))
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Section $section of the profile not kept" }
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    private fun AccountProfileSectionEntity.contentOrNull(): T? = try {
        decode(contentJson)
    } catch (e: Exception) {
        Logger.w(e) { "Section $section of the profile not read" }
        null
    }
}
