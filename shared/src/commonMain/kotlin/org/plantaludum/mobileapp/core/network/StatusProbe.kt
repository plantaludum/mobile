package org.plantaludum.mobileapp.core.network

import co.touchlab.kermit.Logger
import kotlinx.coroutines.withTimeoutOrNull
import org.plantaludum.api.sdk.api.StatusApi
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/** Asks the API whether it answers. */
fun interface StatusProbe {
    suspend fun answers(): Boolean
}

/**
 * Requests the status route. Any answer below 500 passes, a `404` included, so that the app
 * stays online against an API that does not have the route yet.
 */
class ApiStatusProbe(private val statusApi: StatusApi) : StatusProbe {

    override suspend fun answers(): Boolean {
        // Not a client timeout plugin: the SDK client has none, and this works with any engine.
        val status = withTimeoutOrNull(TIMEOUT) {
            try {
                statusApi.getStatus().status
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Logger.w(e) { "The status request got no answer" }
                null
            }
        }
        return status != null && status < 500
    }

    private companion object {
        val TIMEOUT = 5.seconds
    }
}
