package org.plantaludum.mobileapp.core.data

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders

/**
 * Sends the preferred languages of the device with every request so that the API serves
 * vernacular names in them and ranks the feed for them.
 * [tags] is read per request because the user can change the languages while the client lives.
 * The raw tags are sent: the API maps them to its stored language codes. They carry no quality
 * value, because the API reads equal qualities in the order of the header.
 */
fun acceptLanguagePlugin(tags: () -> List<String>) = createClientPlugin("AcceptLanguage") {
    onRequest { request, _ ->
        if (HttpHeaders.AcceptLanguage !in request.headers) {
            request.headers[HttpHeaders.AcceptLanguage] = tags().joinToString(",")
        }
    }
}
