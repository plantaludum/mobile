package org.plantaludum.mobileapp.features.`quiz-detail`.presentation

import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.SpeciesObservation

/**
 * One line of the "Information" panel of an image. Each kind has its own icon. The author and the
 * licence are not part of the panel: the credit line under the image already shows them.
 */
sealed interface InfoRow {
    /**
     * At least one of the two is set. The country is localised and shown first; the locality,
     * in the language of the source, goes on the line below it so that more of it fits.
     */
    data class Place(val country: String?, val locality: String?) : InfoRow

    /** At least one of the two is set; the time goes to the right of the date, on the same line. */
    data class When(val date: String?, val time: String?) : InfoRow

    data class Institution(val name: String) : InfoRow
}

/**
 * The rows of the information panel, in display order. A row whose data is missing or blank is
 * left out (D7), so a sparse GBIF record gives a shorter panel and never a placeholder such as
 * "--:--". An empty list means the image has no panel at all.
 */
fun observationRows(observation: SpeciesObservation, formatter: LocaleFormatter): List<InfoRow> = buildList {
    val country = observation.countryCode.blankToNull()?.let(formatter::countryName)
    val locality = observation.locality.blankToNull()
    if (country != null || locality != null) add(InfoRow.Place(country, locality))

    val date = observation.eventDate.blankToNull()?.let(formatter::formatDate)
    val time = observation.eventTime.blankToNull()?.let(formatter::formatTime)
    if (date != null || time != null) add(InfoRow.When(date, time))

    observation.institutionCode.blankToNull()?.let { add(InfoRow.Institution(it)) }
}

private fun String?.blankToNull(): String? = this?.trim()?.ifEmpty { null }
