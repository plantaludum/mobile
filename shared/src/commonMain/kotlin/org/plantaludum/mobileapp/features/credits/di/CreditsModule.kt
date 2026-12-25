package org.plantaludum.mobileapp.features.credits.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.plantaludum.mobileapp.features.credits.data.CREDITED_PROJECTS
import org.plantaludum.mobileapp.features.credits.data.DefaultLibraryRepository
import org.plantaludum.mobileapp.features.credits.data.DefaultPhotoSourcesRepository
import org.plantaludum.mobileapp.features.credits.data.PhotoSourcesRemoteDataSource
import org.plantaludum.mobileapp.features.credits.data.PlantaludumPhotoSourcesRemoteDataSource
import org.plantaludum.mobileapp.features.credits.data.platformLibraryTargets
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository
import org.plantaludum.mobileapp.features.credits.domain.PhotoSourcesRepository
import org.plantaludum.mobileapp.features.credits.presentation.acknowledgements.AcknowledgementsViewModel
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesViewModel
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailViewModel
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsViewModel
import plantaludum.shared.generated.resources.Res

/** The file that the build exports, see `aboutLibraries {}` in `shared/build.gradle.kts`. */
private const val LIBRARIES_FILE = "files/aboutlibraries.json"

val creditsModule = module {
    single<LibraryRepository> {
        DefaultLibraryRepository(
            readList = { Res.readBytes(LIBRARIES_FILE).decodeToString() },
            targets = platformLibraryTargets,
        )
    }
    single<PhotoSourcesRemoteDataSource> { PlantaludumPhotoSourcesRemoteDataSource(get()) }
    single<PhotoSourcesRepository> { DefaultPhotoSourcesRepository(get()) }
    viewModelOf(::PhotoCreditsViewModel)
    viewModelOf(::LibrariesViewModel)
    viewModel { (libraryId: String) -> LibraryDetailViewModel(libraryId, get()) }
    viewModel { AcknowledgementsViewModel(CREDITED_PROJECTS) }
}
