package com.plcoding.bookpedia.core.data

import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import co.touchlab.kermit.Logger
import io.ktor.client.call.body
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.HttpResponse
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

suspend inline fun <reified T> safeCall(
    execute: () -> HttpResponse
): Result<T, DataError.Remote> {
    val response = try {
        execute()
    } catch(e: SocketTimeoutException) {
        Logger.e(e) { "Network call timed out" }
        return Result.Error(DataError.Remote.REQUEST_TIMEOUT)
    } catch(e: UnresolvedAddressException) {
        Logger.e(e) { "Network call could not resolve host" }
        return Result.Error(DataError.Remote.NO_INTERNET)
    } catch (e: Exception) {
        coroutineContext.ensureActive()
        Logger.e(e) { "Network call failed" }
        return Result.Error(DataError.Remote.UNKNOWN)
    }

    return responseToResult(response)
}

/**
 * As [safeCall], for a screen that tells a missing connection from an answer of the server:
 * [safeCall] reports most failures of the connection as UNKNOWN, and here a request that got no
 * answer is [DataError.Remote.NO_INTERNET].
 */
suspend inline fun <reified T> answeredCall(
    execute: () -> HttpResponse
): Result<T, DataError.Remote> {
    val response = try {
        execute()
    } catch (e: SocketTimeoutException) {
        return Result.Error(DataError.Remote.REQUEST_TIMEOUT)
    } catch (e: HttpRequestTimeoutException) {
        return Result.Error(DataError.Remote.REQUEST_TIMEOUT)
    } catch (e: Exception) {
        coroutineContext.ensureActive()
        Logger.w(e) { "Network call got no answer" }
        return Result.Error(DataError.Remote.NO_INTERNET)
    }

    return responseToResult(response)
}

suspend inline fun <reified T> responseToResult(
    response: HttpResponse
): Result<T, DataError.Remote> {
    return when(response.status.value) {
        in 200..299 -> {
            try {
                Result.Success(response.body<T>())
            } catch(e: Exception) {
                coroutineContext.ensureActive()
                // A 2xx body that can't be deserialized into T (wrong shape, missing fields, no
                // matching converter). Surface it instead of crashing the caller.
                Logger.e(e) { "Failed to deserialize response body" }
                Result.Error(DataError.Remote.SERIALIZATION)
            }
        }
        408 -> Result.Error(DataError.Remote.REQUEST_TIMEOUT)
        429 -> Result.Error(DataError.Remote.TOO_MANY_REQUESTS)
        in 500..599 -> Result.Error(DataError.Remote.SERVER)
        else -> {
            Logger.w { "Unexpected HTTP status ${response.status.value}" }
            Result.Error(DataError.Remote.UNKNOWN)
        }
    }
}
