package org.plantaludum.mobileapp.features.`debug-profile`.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.plantaludum.mobileapp.config.BuildKonfig
import org.plantaludum.mobileapp.core.data.AUTHENTICATED_CLIENT
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileViewModel

val debugProfileModule = module {
    viewModel {
        DebugProfileViewModel(
            sessionRepository = get(),
            apiClient = get(),
        )
    }
}
