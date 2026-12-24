package org.plantaludum.mobileapp.app.shell.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.app.shell.drawer.NavigationDrawerViewModel

val shellModule = module {
    viewModelOf(::NavigationDrawerViewModel)
}
