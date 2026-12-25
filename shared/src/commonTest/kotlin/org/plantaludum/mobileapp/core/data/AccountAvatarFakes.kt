package org.plantaludum.mobileapp.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** The address kept for the signed-in account, set by the test. */
internal class FakeAccountAvatarSource(url: String? = null) : AccountAvatarSource {
    val url = MutableStateFlow(url)

    override fun observe(): Flow<String?> = url
}
