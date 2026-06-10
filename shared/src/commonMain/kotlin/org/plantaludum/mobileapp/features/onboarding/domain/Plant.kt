package org.plantaludum.mobileapp.features.onboarding.domain

import kotlinx.serialization.Serializable

@Serializable
data class Plant(
    val id: Long,
    val scientificName: String,
    val imagesUrl: List<String>
)
