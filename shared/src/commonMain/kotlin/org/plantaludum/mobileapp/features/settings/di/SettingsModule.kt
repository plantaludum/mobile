package org.plantaludum.mobileapp.features.settings.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.settings.presentation.account.AccountViewModel
import org.plantaludum.mobileapp.features.settings.presentation.settings.SettingsViewModel

val settingsModule = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::AccountViewModel)
}
