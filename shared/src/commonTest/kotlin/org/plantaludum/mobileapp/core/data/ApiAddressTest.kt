package org.plantaludum.mobileapp.core.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ApiAddressTest {

    @Test
    fun aRelativeAddressIsPutAfterTheRootOfTheApi() {
        assertEquals(
            "http://10.0.2.2:8081/api/v1/user-profiles/u1/avatar?v=3",
            absoluteApiUrl("/api/v1/user-profiles/u1/avatar?v=3", baseUrl = "http://10.0.2.2:8081"),
        )
    }

    @Test
    fun aRootThatEndsWithASlashGivesOneSlash() {
        assertEquals("https://api.example.org/a/b", absoluteApiUrl("/a/b", baseUrl = "https://api.example.org/"))
        assertEquals("https://api.example.org/a/b", absoluteApiUrl("a/b", baseUrl = "https://api.example.org"))
    }

    @Test
    fun noAddressStaysNoAddress() {
        assertNull(absoluteApiUrl(null, baseUrl = "https://api.example.org"))
    }

    @Test
    fun aBlankAddressIsNoAddress() {
        assertNull(absoluteApiUrl("", baseUrl = "https://api.example.org"))
        assertNull(absoluteApiUrl("  ", baseUrl = "https://api.example.org"))
    }

    @Test
    fun anAbsoluteAddressIsKept() {
        assertEquals("https://cdn.example.org/a.svg", absoluteApiUrl("https://cdn.example.org/a.svg", baseUrl = "https://api.example.org"))
    }
}
