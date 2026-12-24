package org.plantaludum.mobileapp.core.analytics

import com.plcoding.bookpedia.core.data.safeCall
import org.plantaludum.api.sdk.model.RecordUsageStatisticsConsentDtoIn
import org.plantaludum.api.sdk.model.UsageStatisticsConsentDtoOut
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result

/** The answer that the API keeps for an account. */
enum class AccountConsent { Accepted, Refused, NotAnswered }

/** The answer of the signed-in account, kept by the API so that it follows the user between devices. */
interface ConsentRepository {
    suspend fun read(): Result<AccountConsent, DataError.Remote>

    /** Replaces the answer of the account and returns the one that the API now keeps. */
    suspend fun record(accepted: Boolean): Result<AccountConsent, DataError.Remote>
}

class ApiConsentRepository(private val apiClient: ApiClient) : ConsentRepository {

    override suspend fun read(): Result<AccountConsent, DataError.Remote> =
        safeCall<UsageStatisticsConsentDtoOut> {
            apiClient.usageStatisticsConsent.getUsageStatisticsConsent().response
        }.toAccountConsent()

    override suspend fun record(accepted: Boolean): Result<AccountConsent, DataError.Remote> =
        safeCall<UsageStatisticsConsentDtoOut> {
            apiClient.usageStatisticsConsent
                .recordUsageStatisticsConsent(RecordUsageStatisticsConsentDtoIn(accepted))
                .response
        }.toAccountConsent()

    private fun Result<UsageStatisticsConsentDtoOut, DataError.Remote>.toAccountConsent() = when (this) {
        is Result.Error -> this
        is Result.Success -> when (data.status) {
            UsageStatisticsConsentDtoOut.Status.ACCEPTED -> Result.Success(AccountConsent.Accepted)
            UsageStatisticsConsentDtoOut.Status.REFUSED -> Result.Success(AccountConsent.Refused)
            UsageStatisticsConsentDtoOut.Status.NOT_ANSWERED -> Result.Success(AccountConsent.NotAnswered)
            // A status of a later API version is not an answer: the device keeps its own.
            UsageStatisticsConsentDtoOut.Status.UNKNOWN_DEFAULT_OPEN_API -> Result.Error(DataError.Remote.SERIALIZATION)
        }
    }
}
