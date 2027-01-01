package org.plantaludum.mobileapp.features.`species-detail`.domain

import org.plantaludum.mobileapp.core.domain.Error

/** Why a read of a species detail failed. */
sealed interface SpeciesDetailError : Error {
    /** A 404 `TAXON_NOT_FOUND`: no taxon has this id. */
    data object NotFound : SpeciesDetailError

    data object NoConnection : SpeciesDetailError

    data object Timeout : SpeciesDetailError

    data object Other : SpeciesDetailError
}
