package org.plantaludum.mobileapp.features.favorites.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.favorites.data.FavoriteSessionSync
import org.plantaludum.mobileapp.features.favorites.data.network.FavoriteRemoteDataSource
import org.plantaludum.mobileapp.features.favorites.data.network.PlantaludumFavoriteRemoteDataSource
import org.plantaludum.mobileapp.features.favorites.data.repository.DefaultFavoriteRepository
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository
import org.plantaludum.mobileapp.features.favorites.presentation.FavoritesViewModel

val favoritesModule = module {
    singleOf(::PlantaludumFavoriteRemoteDataSource).bind<FavoriteRemoteDataSource>()
    single<FavoriteRepository> {
        DefaultFavoriteRepository(
            favoriteDao = get(),
            remote = get(),
            profileSource = get(),
            taxonMetadataResolver = get(),
            deviceLanguage = get(),
            appScope = get(),
            timeProvider = get(),
            accountGate = get(),
            taxonCachePolicy = get(),
            analytics = get(),
        )
    }
    // Resolved by the app shell rather than at Koin start, so that the auth stack is only built
    // once the UI is up; the shell exists for anonymous and signed-in users alike.
    viewModelOf(::FavoritesViewModel)
    single { FavoriteSessionSync(profileSource = get(), connection = get(), favoriteRepository = get(), scope = get()) }
}
