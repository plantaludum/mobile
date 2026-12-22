package org.plantaludum.mobileapp.features.onboarding.domain

/**
 * A decorative photo of the welcome screen. [attributionText] and [licenseType] are the raw values
 * of the API, rendered with `attributionLabel`.
 */
data class WelcomePhoto(
    val url: String,
    val attributionText: String,
    val licenseType: String,
)
