package org.plantaludum.mobileapp.features.profile.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.profile.data.AccountProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.data.DefaultAccountProfileRepository
import org.plantaludum.mobileapp.features.profile.data.PlantaludumAccountProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
import org.plantaludum.mobileapp.features.profile.presentation.ProfileViewModel

val profileModule = module {
    single<AccountProfileRemoteDataSource> { PlantaludumAccountProfileRemoteDataSource(apiClient = get()) }
    single<AccountProfileRepository> {
        DefaultAccountProfileRepository(dao = get(), remote = get(), profileSource = get(), accountGate = get(), calendar = get())
    }
    viewModelOf(::ProfileViewModel)
}
