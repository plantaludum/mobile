package org.plantaludum.mobileapp.integration.harness

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import org.plantaludum.mobileapp.config.BuildKonfig

/**
 * One scripted answer of the Plantaludum API. [path] is the encoded path and query, as the SDK
 * sends them. A [gate] holds the answer until the test completes it. With [offline] the request
 * gets no answer at all, as without network.
 */
internal data class Reply(
    val path: String,
    val json: String = "{}",
    val status: HttpStatusCode = HttpStatusCode.OK,
    val method: HttpMethod = HttpMethod.Get,
    val gate: Deferred<Unit>? = null,
    val offline: Boolean = false,
) {
    val route = "${method.value} ${Url(BuildKonfig.API_BASE_URL.trimEnd('/') + path)}"
}

/**
 * Answers each request with the next unused [Reply] of the same route. Replies of one route are
 * served in the order they were given; different routes are independent, because a screen may
 * send them concurrently.
 *
 * A request without a scripted reply is answered by the [ambient] reply of its route, if any,
 * as often as it comes, and is then left out of [calls]. It is for a request that the app sends
 * by itself in the background of every scenario of a kind, so that only the scenarios about it
 * script it.
 */
internal class ScriptedApi(replies: List<Reply>, private val ambient: List<Reply> = emptyList()) : AutoCloseable {
    private data class State(
        val unused: List<Reply>,
        val calls: List<String> = emptyList(),
        val bodies: List<String> = emptyList(),
        val unexpected: List<String> = emptyList(),
    )

    private val state = MutableStateFlow(State(replies))

    /** Every request received so far, as `METHOD url`, expected or not. */
    val calls: List<String> get() = state.value.calls

    /** The body of each request of [calls], in the same order; empty for a request without one. */
    val bodies: List<String> get() = state.value.bodies

    val engine = MockEngine { request ->
        val route = "${request.method.value} ${request.url}"
        val body = request.body.toByteArray().decodeToString()
        val background = ambient.firstOrNull { it.route == route }
        val before = state.getAndUpdate { current ->
            val reply = current.unused.firstOrNull { it.route == route }
            if (reply == null && background != null) return@getAndUpdate current
            current.copy(
                unused = if (reply == null) current.unused else current.unused - reply,
                calls = current.calls + route,
                bodies = current.bodies + body,
                unexpected = if (reply == null) current.unexpected + route else current.unexpected,
            )
        }
        val reply = checkNotNull(before.unused.firstOrNull { it.route == route } ?: background) { "Unexpected request: $route" }
        reply.gate?.await()
        if (reply.offline) throw UnresolvedAddressException()
        respond(reply.json, reply.status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
    }

    suspend fun awaitCalls(count: Int) {
        state.first { it.calls.size >= count }
    }

    /**
     * Fails for a request without a reply and for a reply without a request. The data layer maps
     * the exception thrown by [engine] to a domain error, so only this check makes it visible.
     */
    override fun close() {
        engine.close()
        val end = state.value
        check(end.unexpected.isEmpty()) { "Unexpected requests: ${end.unexpected}" }
        check(end.unused.isEmpty()) { "Unused replies: ${end.unused.map { it.route }}" }
    }
}
