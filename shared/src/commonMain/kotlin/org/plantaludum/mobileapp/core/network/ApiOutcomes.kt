package org.plantaludum.mobileapp.core.network

import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.encodedPath
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.coroutines.cancellation.CancellationException

/** What became of a request sent to the API. */
enum class ApiOutcome {
    /** The API answered, with any status below 500. */
    Answered,

    /** The request got no answer, or a `5xx` answer. */
    Failed,
}

/**
 * Carries the outcome of every API request from the HTTP client to [ConnectionMonitor].
 *
 * It exists to break a cycle: the monitor needs the API client for its status request, and the
 * API client would need the monitor to report to it.
 */
class ApiOutcomes {
    // An outcome is only a trigger, so a slow reader may lose the oldest ones.
    private val _outcomes = MutableSharedFlow<ApiOutcome>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val outcomes: SharedFlow<ApiOutcome> = _outcomes.asSharedFlow()

    fun report(outcome: ApiOutcome) {
        _outcomes.tryEmit(outcome)
    }
}

/** Path of the status route. Its requests are the connection check itself, so they are not reported. */
internal const val STATUS_PATH = "/api/v1/status"

/**
 * Reports each request of the client to [outcomes]. A cancelled request reports nothing, because
 * the caller gave up and the API said nothing.
 */
fun apiOutcomesPlugin(outcomes: ApiOutcomes) = createClientPlugin("ApiOutcomes") {
    on(Send) { request ->
        if (request.url.encodedPath.endsWith(STATUS_PATH)) return@on proceed(request)
        val call = try {
            proceed(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            outcomes.report(ApiOutcome.Failed)
            throw e
        }
        outcomes.report(if (call.response.status.value >= 500) ApiOutcome.Failed else ApiOutcome.Answered)
        call
    }
}
