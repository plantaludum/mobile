package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.SpeciesObservation
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.humanizeLicence

/** One line of the "Information" panel of an image. Each kind has its own icon. */
sealed interface InfoRow {
    /** At least one of the two is set. */
    data class Credit(val author: String?, val licence: String?) : InfoRow

    /** At least one of the two is set. The country is localised; the locality is the source text. */
    data class Place(val country: String?, val locality: String?) : InfoRow

    data class Date(val date: String) : InfoRow

    data class Time(val time: String) : InfoRow

    data class Institution(val name: String) : InfoRow
}

/**
 * The rows of the information panel, in display order. A row whose data is missing or blank is
 * left out (D7), so a sparse GBIF record gives a shorter panel and never a placeholder such as
 * "--:--". An empty list means the image has no panel at all.
 */
fun observationRows(observation: SpeciesObservation, formatter: LocaleFormatter): List<InfoRow> = buildList {
    val author = (observation.creator.blankToNull() ?: observation.rightsHolder.blankToNull())
    val licence = humanizeLicence(observation.licenseType)
    if (author != null || licence != null) add(InfoRow.Credit(author, licence))

    val country = observation.countryCode.blankToNull()?.let(formatter::countryName)
    val locality = observation.locality.blankToNull()
    if (country != null || locality != null) add(InfoRow.Place(country, locality))

    observation.eventDate.blankToNull()?.let { add(InfoRow.Date(formatter.formatDate(it))) }
    observation.eventTime.blankToNull()?.let(formatter::formatTime)?.let { add(InfoRow.Time(it)) }
    observation.institutionCode.blankToNull()?.let { add(InfoRow.Institution(it)) }
}

private fun String?.blankToNull(): String? = this?.trim()?.ifEmpty { null }
