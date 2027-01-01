package org.plantaludum.mobileapp.features.`species-detail`.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.`species-detail`.data.DefaultSpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.data.PlantaludumSpeciesDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`species-detail`.data.SpeciesDetailRemoteDataSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailCachePolicy
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailViewModel
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryViewModel

val speciesDetailModule = module {
    single { SpeciesDetailCachePolicy() }
    singleOf(::PlantaludumSpeciesDetailRemoteDataSource).bind<SpeciesDetailRemoteDataSource>()
    singleOf(::DefaultSpeciesDetailRepository).bind<SpeciesDetailRepository>()
    viewModel { (taxonId: String) -> SpeciesDetailViewModel(taxonId = taxonId, repository = get()) }
    viewModel { (taxonId: String) -> SpeciesGalleryViewModel(taxonId = taxonId, repository = get()) }
}
