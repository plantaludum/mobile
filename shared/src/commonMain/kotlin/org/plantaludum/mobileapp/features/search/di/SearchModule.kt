package org.plantaludum.mobileapp.features.search.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.search.presentation.search.SearchViewModel

/** EXP-02A: the search screen's ViewModel; [QuizRepository] comes from `exploreModule`. */
val searchModule = module {
    viewModelOf(::SearchViewModel)
}
