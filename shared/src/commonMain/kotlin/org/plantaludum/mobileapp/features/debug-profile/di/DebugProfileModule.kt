package org.plantaludum.mobileapp.features.`debug-profile`.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.auth.service.SessionRepository
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileViewModel

val debugProfileModule = module {
    viewModel {
        val sessionRepository = get<SessionRepository>()
        DebugProfileViewModel(
            profileSource = get<ProfileSource>(),
            apiClient = get(),
            logoutAction = { sessionRepository.logout() },
        )
    }
}
