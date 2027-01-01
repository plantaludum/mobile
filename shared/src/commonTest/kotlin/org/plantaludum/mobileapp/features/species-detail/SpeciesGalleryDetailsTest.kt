package org.plantaludum.mobileapp.features.`species-detail`

import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.speciesLineName
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesPhotoDetails
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesPhotoPlace
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.speciesPhotoDetails
import kotlin.test.Test
import kotlin.test.assertEquals

/** Dates and countries as a device in French writes them. */
private object FrenchFormatter : LocaleFormatter by PlatformLocaleFormatter {
    override fun countryName(isoCode: String): String? = mapOf("FR" to "France")[isoCode]
    override fun formatDate(isoDate: String): String = if (isoDate == "2026-04-12") "12 avril 2026" else isoDate
}

class SpeciesGalleryDetailsTest {

    @Test
    fun aPhotoShowsItsCreditItsDateAndItsPlaceInTheLanguageOfTheApp() {
        assertEquals(
            SpeciesPhotoDetails("Adrian Matala — CC BY-NC", "12 avril 2026", SpeciesPhotoPlace("Provence-Alpes-Côte d'Azur", "France")),
            speciesPhotoDetails(speciesPhoto(1), FrenchFormatter),
        )
    }

    @Test
    fun aPhotoWithoutAPlaceHasNoPlaceAndKeepsItsCreditAndItsDate() {
        val photo = speciesPhoto(1, locality = null).copy(countryCode = null)

        assertEquals(SpeciesPhotoDetails("Adrian Matala — CC BY-NC", "12 avril 2026", place = null), speciesPhotoDetails(photo, FrenchFormatter))
        assertEquals(null, speciesPhotoDetails(photo.copy(locality = "  ", countryCode = ""), FrenchFormatter).place)
    }

    @Test
    fun aPlaceIsShownWithTheOnlyPartThatIsKnown() {
        assertEquals(SpeciesPhotoPlace(null, "France"), speciesPhotoDetails(speciesPhoto(1, locality = null), FrenchFormatter).place)
        assertEquals(
            SpeciesPhotoPlace("Lac Léman", null),
            speciesPhotoDetails(speciesPhoto(1, locality = "Lac Léman").copy(countryCode = "ZZ"), FrenchFormatter).place,
        )
    }

    @Test
    fun aPhotoWithoutADateHasNoDate() {
        assertEquals(null, speciesPhotoDetails(speciesPhoto(1).copy(eventDate = " "), FrenchFormatter).date)
    }

    @Test
    fun theSpeciesLineOfTheClassificationIsTheCanonicalName() {
        assertEquals("Papaver rhoeas", speciesLineName(coquelicotTaxon()))
    }

    @Test
    fun theSpeciesLineFallsBackToTheFullNameWithoutACanonicalName() {
        assertEquals("Papaver rhoeas L.", speciesLineName(coquelicotTaxon().copy(canonicalName = null)))
        assertEquals("Papaver rhoeas L.", speciesLineName(coquelicotTaxon().copy(canonicalName = " ")))
    }
}
