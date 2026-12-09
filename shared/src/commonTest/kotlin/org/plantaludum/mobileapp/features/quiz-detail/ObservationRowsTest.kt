package org.plantaludum.mobileapp.features.`quiz-detail`

import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.SpeciesObservation
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.InfoRow
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.observationRows
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private object FakeFormatter : LocaleFormatter {
    override fun countryName(isoCode: String): String? = mapOf("ES" to "Espagne", "FR" to "France")[isoCode]
    override fun formatDate(isoDate: String): String = "date($isoDate)"
    override fun formatTime(isoTime: String): String? = isoTime.take(5).takeIf { it.length == 5 }
}

private fun observation(
    creator: String? = "Alex",
    rightsHolder: String? = null,
    licenseType: String = "CC_BY_NC",
    eventDate: String = "2021-05-21",
    eventTime: String? = "10:59:13",
    countryCode: String? = "ES",
    locality: String? = "Marroquina, 28030 Madrid, España",
    institutionCode: String? = "iNaturalist",
) = SpeciesObservation(
    id = 1, imageUrl = "https://example.org/a.jpg", attributionText = "Alex — CC_BY_NC", licenseType = licenseType,
    creator = creator, rightsHolder = rightsHolder, eventDate = eventDate, eventTime = eventTime,
    countryCode = countryCode, locality = locality, institutionCode = institutionCode,
)

class ObservationRowsTest {

    @Test
    fun allRowsWhenEveryValueIsKnown() {
        assertEquals(
            listOf(
                InfoRow.Credit("Alex", "CC BY-NC"),
                InfoRow.Place("Espagne", "Marroquina, 28030 Madrid, España"),
                InfoRow.Date("date(2021-05-21)"),
                InfoRow.Time("10:59"),
                InfoRow.Institution("iNaturalist"),
            ),
            observationRows(observation(), FakeFormatter),
        )
    }

    @Test
    fun aMissingTimeHidesItsRowInsteadOfShowingAPlaceholder() {
        val rows = observationRows(observation(eventTime = null), FakeFormatter)
        assertTrue(rows.none { it is InfoRow.Time })
        assertTrue(observationRows(observation(eventTime = "  "), FakeFormatter).none { it is InfoRow.Time })
    }

    @Test
    fun anUnknownCountryKeepsTheLocalityAndNeverShowsTheCode() {
        val rows = observationRows(observation(countryCode = "ZZ"), FakeFormatter)
        assertEquals(InfoRow.Place(null, "Marroquina, 28030 Madrid, España"), rows.filterIsInstance<InfoRow.Place>().single())
    }

    @Test
    fun noCountryAndNoLocalityHidesThePlaceRow() {
        val rows = observationRows(observation(countryCode = null, locality = null), FakeFormatter)
        assertTrue(rows.none { it is InfoRow.Place })
    }

    @Test
    fun theRightsHolderStandsInForAMissingCreator() {
        val rows = observationRows(observation(creator = " ", rightsHolder = "Jane"), FakeFormatter)
        assertEquals(InfoRow.Credit("Jane", "CC BY-NC"), rows.first())
    }

    @Test
    fun localityAndInstitutionAreShownAsTheSourceWroteThem() {
        val rows = observationRows(observation(locality = "Krimpen aan den IJssel - EZH-bos", institutionCode = "NLBIF"), FakeFormatter)
        assertTrue(InfoRow.Place("Espagne", "Krimpen aan den IJssel - EZH-bos") in rows)
        assertTrue(InfoRow.Institution("NLBIF") in rows)
    }

    @Test
    fun aMissingInstitutionHidesItsRow() {
        assertTrue(observationRows(observation(institutionCode = null), FakeFormatter).none { it is InfoRow.Institution })
    }

    @Test
    fun nothingKnownGivesNoRowAtAll() {
        val rows = observationRows(
            observation(creator = null, licenseType = "UNKNOWN", eventDate = "", eventTime = null, countryCode = null, locality = null, institutionCode = null),
            FakeFormatter,
        )
        assertEquals(emptyList(), rows)
    }
}
