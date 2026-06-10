package org.plantaludum.mobileapp.features.onboarding.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.onboarding.data.network.GbifRemotePlantDataSource
import org.plantaludum.mobileapp.features.onboarding.data.network.RemotePlantDataSource
import org.plantaludum.mobileapp.features.onboarding.data.repository.DefaultPlantRepository
import org.plantaludum.mobileapp.features.onboarding.domain.PlantRepository

var onboardingModule = module {
    singleOf(::GbifRemotePlantDataSource).bind<RemotePlantDataSource>()
    singleOf(::DefaultPlantRepository).bind<PlantRepository>()
}