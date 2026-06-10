package org.plantaludum.mobileapp.features.onboarding.data.mappers

import org.plantaludum.gbif.sdk.occurrence.model.MediaObject
import org.plantaludum.gbif.sdk.occurrence.model.MediaType
import org.plantaludum.gbif.sdk.occurrence.model.Occurrence
import org.plantaludum.mobileapp.features.onboarding.domain.Plant

fun Occurrence.toPlant() = Plant(
        id = this.key ?: -1,
        scientificName = this.scientificName ?: "",
        imagesUrl = this.media?.mapNotNull {
            if (it.type != MediaObject.Type.STILL_IMAGE) {
                null
            }
            it.identifier
        } ?: emptyList()
    )
