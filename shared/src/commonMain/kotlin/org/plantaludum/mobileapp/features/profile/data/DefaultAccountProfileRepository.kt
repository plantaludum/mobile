package org.plantaludum.mobileapp.features.profile.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.database.profile.AccountProfileDao
import org.plantaludum.mobileapp.core.domain.Calendar
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.domain.AccountProfile
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository

/**
 * Network first, then one cached row per account. [accountGate] is asked before the requests, so
 * that they never carry the token of another account, and again before the row is written.
 */
class DefaultAccountProfileRepository(
    private val dao: AccountProfileDao,
    private val remote: AccountProfileRemoteDataSource,
    private val profileSource: ProfileSource,
    private val accountGate: AccountGate,
    private val calendar: Calendar,
) : AccountProfileRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(): Flow<AccountProfile?> = profileSource.profile
        .map { it?.subject }
        .distinctUntilChanged()
        .flatMapLatest { subject ->
            if (subject == null) flowOf(null) else dao.observe(subject).map { it?.toAccountProfile() }
        }

    override suspend fun refresh(): EmptyResult<DataError> {
        val subject = accountGate.currentSubject() ?: return Result.Success(Unit)
        val (profile, statistics) = coroutineScope {
            val profile = async { remote.ownProfile() }
            val statistics = async { remote.statistics(calendar.timeZone.id) }
            profile.await() to statistics.await()
        }
        if (profile is Result.Error || statistics is Result.Error) {
            val errors = listOfNotNull((profile as? Result.Error)?.error, (statistics as? Result.Error)?.error)
            // A missing connection is the more useful thing to say when the two requests disagree.
            return Result.Error(errors.firstOrNull { it == DataError.Remote.NO_INTERNET } ?: errors.first())
        }
        profile as Result.Success
        statistics as Result.Success
        // The answers belong to [subject]: they must not land under an account that signed in meanwhile.
        if (accountGate.currentSubject() != subject || profile.data.id != subject) return Result.Success(Unit)
        val row = toEntityOrNull(subject, profile.data, statistics.data, calendar.now())
            ?: return Result.Error(DataError.Remote.SERIALIZATION)
        return try {
            dao.upsert(row)
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Account profile not kept" }
            Result.Error(DataError.Local.UNKNOWN)
        }
    }
}
