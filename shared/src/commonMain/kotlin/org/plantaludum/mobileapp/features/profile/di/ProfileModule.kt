package org.plantaludum.mobileapp.features.profile.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.profile.data.AccountProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.data.AccountProfileSessionRefresh
import org.plantaludum.mobileapp.features.profile.data.DefaultAccountProfileRepository
import org.plantaludum.mobileapp.features.profile.data.DefaultUserProfileRepository
import org.plantaludum.mobileapp.features.profile.data.PlantaludumAccountProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.data.PlantaludumUserProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.data.UserProfileRemoteDataSource
import org.plantaludum.mobileapp.features.profile.domain.AccountProfileRepository
import org.plantaludum.mobileapp.features.profile.domain.UserProfileRepository
import org.plantaludum.mobileapp.features.profile.presentation.ProfileViewModel
import org.plantaludum.mobileapp.features.profile.presentation.publicquizzes.PublicQuizzesViewModel
import org.plantaludum.mobileapp.features.profile.presentation.user.UserProfileViewModel

val profileModule = module {
    single<AccountProfileRemoteDataSource> { PlantaludumAccountProfileRemoteDataSource(apiClient = get()) }
    single<AccountProfileRepository> {
        DefaultAccountProfileRepository(dao = get(), remote = get(), profileSource = get(), accountGate = get(), calendar = get())
    }
    single { AccountProfileSessionRefresh(profileSource = get(), repository = get(), scope = get()) }
    single<UserProfileRemoteDataSource> { PlantaludumUserProfileRemoteDataSource(apiClient = get()) }
    single<UserProfileRepository> { DefaultUserProfileRepository(remote = get(), quizzes = get(), calendar = get()) }
    viewModelOf(::ProfileViewModel)
    viewModel { (userId: String, username: String) -> UserProfileViewModel(userId, username, profiles = get(), calendar = get()) }
    viewModel { (userId: String, username: String) -> PublicQuizzesViewModel(userId, username, profiles = get()) }
}
