package org.plantaludum.mobileapp.features.onboarding.data.mappers

import org.plantaludum.api.sdk.model.MediaDtoOut
import org.plantaludum.mobileapp.features.onboarding.domain.WelcomePhoto

fun MediaDtoOut.toWelcomePhoto() = WelcomePhoto(
    url = url,
    attributionText = attributionText,
    licenseType = licenseType,
)
