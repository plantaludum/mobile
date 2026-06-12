package org.plantaludum.mobileapp.features.`debug-profile`.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.data.AUTHENTICATED_CLIENT
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileViewModel

// Resource server base URL comes from the active BuildKonfig flavor (per-platform in dev).
private val USER_INFO_URL = "${BuildKonfig.API_BASE_URL}/api/user/info"

val debugProfileModule = module {
    viewModel {
        DebugProfileViewModel(
            sessionRepository = get(),
            apiClient = get(named(AUTHENTICATED_CLIENT)),
            userInfoUrl = USER_INFO_URL,
        )
    }
}
