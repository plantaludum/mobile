package org.plantaludum.mobileapp.features.`species-select`.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`species-select`.data.DefaultSpeciesSearchRepository
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesSearchRepository

val speciesSelectModule = module {
    singleOf(::DefaultSpeciesSearchRepository).bind<SpeciesSearchRepository>()
}
