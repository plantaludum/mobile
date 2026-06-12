package org.plantaludum.mobileapp.features.`debug-profile`.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`debug-profile`.presentation.DebugProfileViewModel

val debugProfileModule = module {
    viewModelOf(::DebugProfileViewModel)
}
