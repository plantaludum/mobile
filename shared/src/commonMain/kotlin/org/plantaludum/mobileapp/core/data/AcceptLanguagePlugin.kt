package org.plantaludum.mobileapp.core.data

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders

/**
 * Sends the device language with every request so that the API serves vernacular names in it.
 * [tag] is read per request because the user can change the language while the client lives.
 * The raw tag is sent: the API maps it to its stored language codes.
 */
fun acceptLanguagePlugin(tag: () -> String) = createClientPlugin("AcceptLanguage") {
    onRequest { request, _ ->
        if (HttpHeaders.AcceptLanguage !in request.headers) {
            request.headers[HttpHeaders.AcceptLanguage] = tag()
        }
    }
}
