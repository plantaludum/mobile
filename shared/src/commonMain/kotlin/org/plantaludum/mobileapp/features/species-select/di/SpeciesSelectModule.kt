package org.plantaludum.mobileapp.features.`species-select`.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`species-select`.data.DefaultSpeciesSearchRepository
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository
import org.plantaludum.mobileapp.features.`species-select`.presentation.SpeciesSelectViewModel

val speciesSelectModule = module {
    singleOf(::DefaultSpeciesSearchRepository).bind<SpeciesSearchRepository>()
    // The route arguments (draft ids, free slots) are passed with parametersOf by the screen.
    viewModel { (excludedTaxonIds: List<String>, remainingSlots: Int) ->
        SpeciesSelectViewModel(get(), get(), excludedTaxonIds, remainingSlots, connection = get())
    }
}
