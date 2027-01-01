package org.plantaludum.mobileapp.features.`species-detail`

import org.plantaludum.mobileapp.core.i18n.RangeTexts
import org.plantaludum.mobileapp.features.`species-detail`.domain.ChosenOption
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionFieldKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNode
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNodeType
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSourceKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionValue
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.DidYouKnowKind
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.KeyFactKind
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.PlantTypeFact
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.RecogniseGroupKind
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SheetLine
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesSheet
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesSheetLayout
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesSheetTexts
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.speciesSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val FLORA = DescriptionSource(DescriptionSourceKind.ISBN, "9782410013184")
private val WEBSITE = DescriptionSource(DescriptionSourceKind.URL, "https://www.tela-botanica.org/bdtfx-nn-47284")

private val texts = SpeciesSheetTexts(
    typeFact = {
        when (it) {
            PlantTypeFact.ANNUAL_HERB -> "Annual herb"
            PlantTypeFact.BIENNIAL_HERB -> "Biennial herb"
            PlantTypeFact.PERENNIAL_HERB -> "Perennial herb"
            PlantTypeFact.WOODY_PERENNIAL -> "Woody perennial"
        }
    },
    range = RangeTexts(
        number = { value -> if (value >= 1000) "${(value / 1000).toInt()},${(value % 1000).toInt().toString().padStart(3, '0')}" else value.toInt().toString() },
        withUnit = { number, unit -> "$number $unit" },
        upTo = { "Up to $it" },
        between = { min, max -> "From $min to $max" },
    ),
    soilLabel = "Soil",
    labelledValue = { label, value -> "$label: $value" },
)

private fun group(path: String, label: String?, vararg children: DescriptionNode, openedBy: String? = null) =
    DescriptionNode(path, DescriptionNodeType.GROUP, label, openedBy, children = children.toList())

private fun list(path: String, vararg items: DescriptionNode, openedBy: String? = null) =
    DescriptionNode(path, DescriptionNodeType.LIST, label = null, openedBy = openedBy, children = items.toList())

private fun item(path: String, vararg children: DescriptionNode) =
    DescriptionNode(path, DescriptionNodeType.ITEM, label = null, children = children.toList())

private fun option(key: String, label: String?, weight: Double = 1.0) = ChosenOption(key, label, weight)

private fun choice(
    path: String,
    label: String?,
    options: List<ChosenOption>,
    verified: Boolean = false,
    sources: List<DescriptionSource> = emptyList(),
    kind: DescriptionFieldKind = DescriptionFieldKind.WEIGHTED_CHOICE,
    openedBy: String? = null,
    children: List<DescriptionNode> = emptyList(),
) = DescriptionNode(path, DescriptionNodeType.FIELD, label, openedBy, kind, null, DescriptionValue.Choice(options), sources, verified, children)

private fun range(path: String, label: String, min: Double, max: Double, unit: String?, verified: Boolean = false, sources: List<DescriptionSource> = emptyList()) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, null, DescriptionFieldKind.RANGE, unit, DescriptionValue.Range(min, max), sources, verified)

private fun text(path: String, label: String?, text: String, verified: Boolean = false, sources: List<DescriptionSource> = emptyList(), openedBy: String? = null) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, openedBy, DescriptionFieldKind.TEXT, null, DescriptionValue.Text(text), sources, verified)

private fun taxonName(path: String, label: String, name: String, taxonId: String?, verified: Boolean = false) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, null, DescriptionFieldKind.TAXON_NAME, null, DescriptionValue.TaxonName(name, taxonId), emptyList(), verified)

private fun months(vararg keysAndLabels: Pair<String, String>) = keysAndLabels.map { (key, label) -> option(key, label) }

private fun description(vararg sections: DescriptionNode, filled: Int = 0, verified: Int = 0) =
    SpeciesDescription("4C6QK", filled, verified, sections.toList())

private const val STEM = "morphology.vegetative.type.herbaceous.visible-aerian-stem"
private const val LEAF = "morphology.vegetative.leaves.leaves"
private const val FLOWER = "morphology.reproductive.flower"
private const val LOOK_ALIKE = "not-confuse.confusion-threat.yes"

/** The description of the Coquelicot (Papaver rhoeas), with the paths and option keys of the Botascopia schema and French labels. */
private val coquelicot = description(
    group(
        "morphology", "Description morphologique",
        group(
            "morphology.life-mode", "Mode de vie",
            choice("morphology.life-mode.milieu", "Milieu", listOf(option("terrestrial", "terrestre")), verified = true),
            choice("morphology.life-mode.dev-type", "Type de développement", listOf(option("annual", "annuelle")), verified = true, sources = listOf(FLORA)),
        ),
        group(
            "morphology.outlook", "Apparence générale",
            range("morphology.outlook.maximal-height", "Hauteur maximale", 0.0, 80.0, "cm", verified = true, sources = listOf(FLORA)),
        ),
        group(
            "morphology.vegetative", "Appareil végétatif",
            choice("morphology.vegetative.latex", "Présence de latex", listOf(option("yes", "oui"))),
            choice(
                "morphology.vegetative.type", "Type de plante", listOf(option("herbaceous", "herbacée")), verified = true, sources = listOf(FLORA),
                children = listOf(
                    group(
                        "morphology.vegetative.type.herbaceous", "Plantes herbacées",
                        choice(
                            STEM, "Tige aérienne visible", listOf(option("yes", "oui")),
                            children = listOf(
                                group(
                                    "$STEM.yes", "Tige",
                                    choice(
                                        "$STEM.yes.stature", "Stature",
                                        listOf(option("erect", "érigée", 0.9), option("prostrate-then-erect", "couchée puis redressée", 0.1)),
                                        verified = true, sources = listOf(FLORA),
                                    ),
                                    choice(
                                        "$STEM.yes.hair", "Tige poilue", listOf(option("yes", "oui")), verified = true,
                                        children = listOf(
                                            group(
                                                "$STEM.yes.hair.yes", "Poils de la tige",
                                                choice("$STEM.yes.hair.yes.type", "Type de pilosité", listOf(option("hispid", "hispide"))),
                                                openedBy = "yes",
                                            ),
                                        ),
                                    ),
                                    choice(
                                        "$STEM.yes.section", "Section", listOf(option("other", "autre")),
                                        children = listOf(text("$STEM.yes.section.other", null, "anguleuse", openedBy = "other")),
                                    ),
                                    openedBy = "yes",
                                ),
                            ),
                        ),
                        openedBy = "herbaceous",
                    ),
                ),
            ),
            choice(
                "morphology.vegetative.leaves", "Système foliaire", listOf(option("leaves", "feuilles")),
                children = listOf(
                    list(
                        LEAF,
                        item(
                            "$LEAF.type0",
                            choice("$LEAF.type0.position", "Position", listOf(option("base", "basale"))),
                            choice("$LEAF.type0.phyllotaxy", "Phyllotaxie", listOf(option("alternate", "alterne")), verified = true),
                        ),
                        item(
                            "$LEAF.type1",
                            choice("$LEAF.type1.position", "Position", listOf(option("superior", "supérieure"))),
                            text("$LEAF.type1.sign", "Signe distinctif", "Feuilles profondément découpées"),
                        ),
                        openedBy = "leaves",
                    ),
                ),
            ),
        ),
        choice(
            "morphology.reproductive", "Appareil reproducteur", listOf(option("flower", "fleur")), kind = DescriptionFieldKind.SINGLE_CHOICE,
            children = listOf(
                group(
                    FLOWER, "Plantes à fleur",
                    group(
                        "$FLOWER.inflorescence", "Fleurs et inflorescences",
                        choice("$FLOWER.inflorescence.type", "Type d'inflorescence", listOf(option("large-flower", "fleurs non réduites")), verified = true),
                    ),
                    group(
                        "$FLOWER.fruit", "Fruit",
                        choice("$FLOWER.fruit.type", "Type de fruit", listOf(option("capsule", "capsule")), verified = true, sources = listOf(FLORA)),
                        choice("$FLOWER.fruit.dehiscence", "Fruit déhiscent à maturité", listOf(option("yes", "oui"))),
                    ),
                    choice(
                        "$FLOWER.season-flower", "Saison de floraison",
                        months("may" to "mai", "june" to "juin", "july" to "juillet", "august" to "août"),
                        verified = true, sources = listOf(FLORA), kind = DescriptionFieldKind.MULTIPLE_CHOICE,
                    ),
                    choice(
                        "$FLOWER.season-fruit", "Saison de fructification",
                        months("july" to "juillet", "august" to "août", "september" to "septembre", "october" to "octobre"),
                        kind = DescriptionFieldKind.MULTIPLE_CHOICE,
                    ),
                    openedBy = "flower",
                ),
            ),
        ),
        text("morphology.particular-signs", "Signes particuliers", "Pétales rouges tachés de noir à la base"),
    ),
    group(
        "ecology", "Écologie",
        group(
            "ecology.habitat", "Habitat",
            range("ecology.habitat.amplitude", "Amplitude altitudinale (mètres)", 0.0, 1700.0, "m", verified = true, sources = listOf(WEBSITE)),
            text("ecology.habitat.preferred-habitat", "Habitats préférentiels", "Champs, friches et bords de chemins"),
            choice("ecology.habitat.freeze", "Tolérance au gel", listOf(option("yes", "oui"))),
        ),
        group(
            "ecology.preferences", "Préférences physico-chimiques",
            choice("ecology.preferences.light", "Lumière", listOf(option("heliophile", "7 - héliophile")), sources = listOf(WEBSITE)),
            choice("ecology.preferences.ph", "Réaction (pH)", listOf(option("7", "7 - basophile")), verified = true, sources = listOf(FLORA)),
            choice("ecology.preferences.soil-humidity", "Humidité du sol", listOf(option("4", "4 - mésoxérophile")), verified = true, sources = listOf(FLORA, WEBSITE)),
            choice("ecology.preferences.nitrogen", "Richesse en azote (N)", listOf(option("6", "6 - méso-eutrophile")), verified = true),
        ),
        group(
            "ecology.reprod", "Reproduction (sexuée et végetative)",
            choice(
                "ecology.reprod.pollination", "Système de pollinisation", listOf(option("insects", "insectes")),
                children = listOf(
                    choice(
                        "ecology.reprod.pollination.insects", "Grand(s) groupe(s) d'insectes pollinisateurs",
                        listOf(option("hymenoptera", "hyménoptères")), openedBy = "insects",
                    ),
                ),
            ),
            choice("ecology.reprod.dispersion", "Dispersion", listOf(option("gravity", "gravité", 0.3), option("wind", "vent", 0.7))),
        ),
    ),
    group(
        "repartition", "Aire de répartition, statuts de conservation et de protection",
        choice("repartition.indigenous", "Indigénat en France métropolitaine", listOf(option("indigenous", "indigène")), verified = true, sources = listOf(FLORA)),
        choice("repartition.protection", "Statut de protection", listOf(option("no", "non"))),
    ),
    group(
        "properties", "Anecdote, propriétés et usages",
        text("properties.anecdote", "Anecdote", "Une seule plante peut produire 50 000 graines.", verified = true, sources = listOf(FLORA)),
        choice(
            "properties.usages", "Usages actuels et/ou passés",
            listOf(option("medicinal-properties", "propriétés médicinales", 0.4), option("decoration", "ornement", 0.6)),
        ),
        text("properties.property", "Précisions sur les usages et les propriétés de la plante", "Les pétales servent en infusion."),
        choice(
            "properties.human-toxicity", "Cette plante est-elle connue pour sa toxicité pour l'être humain ?", listOf(option("yes", "oui")),
            verified = true, sources = listOf(WEBSITE),
            children = listOf(
                choice("properties.human-toxicity.yes", "La plante est toxique au niveau", listOf(option("all", "toute la plante")), openedBy = "yes"),
            ),
        ),
        choice("properties.allergy", "Cette plante est-elle connue pour être allergisante ?", listOf(option("no", "non"))),
    ),
    group(
        "not-confuse", "Ne pas confondre avec",
        choice(
            "not-confuse.confusion-threat", "Risque de confusion", listOf(option("yes", "oui")),
            children = listOf(
                list(
                    LOOK_ALIKE,
                    item(
                        "$LOOK_ALIKE.type0",
                        taxonName("$LOOK_ALIKE.type0.name", "Nom scientifique", "Papaver dubium", taxonId = "4C6PM", verified = true),
                        text("$LOOK_ALIKE.type0.description", "Description", "Capsule allongée, pétales plus pâles"),
                    ),
                    item("$LOOK_ALIKE.type1", taxonName("$LOOK_ALIKE.type1.name", "Nom scientifique", "Papaver gr. argemone", taxonId = null)),
                    openedBy = "yes",
                ),
            ),
        ),
    ),
    filled = 242,
    verified = 185,
)

class SpeciesSheetTest {

    private val sheet = speciesSheet(coquelicot, texts)

    private fun SpeciesSheet.group(kind: RecogniseGroupKind) = recognise?.groups?.firstOrNull { it.kind == kind }

    private fun List<SheetLine>.read() = map { "${it.label}: ${it.text}" }

    @Test
    fun aPathIsComparedWithoutItsListIndexes() {
        assertEquals("morphology.vegetative.leaves.leaves.position", SpeciesSheetLayout.normalized("$LEAF.type0.position"))
        assertEquals(LOOK_ALIKE, SpeciesSheetLayout.normalized("$LOOK_ALIKE.type12"))
        assertEquals("a.list.inner.field", SpeciesSheetLayout.normalized("a.list.type3.inner.type10.field"))
        // "type" is also the key of real fields, and "type01" is not an index the API writes.
        assertEquals("morphology.vegetative.type.woody.type", SpeciesSheetLayout.normalized("morphology.vegetative.type.woody.type"))
        assertEquals("a.type01.typeface", SpeciesSheetLayout.normalized("a.type01.typeface"))
        assertEquals("type0.a", SpeciesSheetLayout.normalized("type0.a"))
    }

    @Test
    fun theSeasonKeysOfTheSchemaAreTheTwelveMonthsInOrder() {
        assertEquals(1, SpeciesSheetLayout.monthOf("january"))
        assertEquals(8, SpeciesSheetLayout.monthOf("august"))
        assertEquals(12, SpeciesSheetLayout.monthOf("december"))
        assertNull(SpeciesSheetLayout.monthOf("August"))
        assertNull(SpeciesSheetLayout.monthOf("13"))
    }

    @Test
    fun theCoquelicotHasItsThreeKeyFacts() {
        assertEquals(listOf(KeyFactKind.TYPE, KeyFactKind.HEIGHT, KeyFactKind.INDIGENOUS), sheet.keyFacts.map { it.kind })
        assertEquals(listOf("Annual herb", "Up to 80 cm", "Indigène"), sheet.keyFacts.map { it.text })
    }

    @Test
    fun theTypeFactKeepsItsTwoValuesForTheSourcesSheet() {
        val line = sheet.keyFacts.first().line

        assertEquals("Annual herb", line.text)
        assertEquals(listOf("Type de plante: herbacée", "Type de développement: annuelle"), line.parts.read())
        assertTrue(line.verified)
        assertEquals(listOf(FLORA), line.sources)
    }

    @Test
    fun theCoquelicotHasItsTwoTextsTheAnecdoteFirst() {
        assertEquals(listOf(DidYouKnowKind.ANECDOTE, DidYouKnowKind.PROPERTIES), sheet.didYouKnow.map { it.kind })
        assertEquals(
            listOf("Anecdote: Une seule plante peut produire 50 000 graines.", "Précisions sur les usages et les propriétés de la plante: Les pétales servent en infusion."),
            sheet.didYouKnow.map { it.line }.read(),
        )
        assertTrue(sheet.didYouKnow.first().line.verified)
        assertFalse(sheet.didYouKnow.last().line.verified)
    }

    @Test
    fun theHabitGroupListsTheFieldsUnderTheTypeOfPlantThenTheParticularSigns() {
        assertEquals(
            listOf(
                "Tige aérienne visible: oui",
                "Stature: érigée, couchée puis redressée",
                "Tige poilue: oui",
                "Type de pilosité: hispide",
                "Section: autre",
                "Section: anguleuse",
                "Signes particuliers: Pétales rouges tachés de noir à la base",
            ),
            sheet.group(RecogniseGroupKind.HABIT)?.lines?.read(),
        )
    }

    @Test
    fun theLeavesGroupListsEachLeafOfTheListInOrder() {
        assertEquals(
            listOf("Position: basale", "Phyllotaxie: alterne", "Position: supérieure", "Signe distinctif: Feuilles profondément découpées"),
            sheet.group(RecogniseGroupKind.LEAVES)?.lines?.read(),
        )
    }

    @Test
    fun theFlowersAndTheFruitsHaveTheirGroupsWithoutTheSeasons() {
        assertEquals(listOf("Type d'inflorescence: fleurs non réduites"), sheet.group(RecogniseGroupKind.FLOWERS)?.lines?.read())
        assertEquals(listOf("Type de fruit: capsule", "Fruit déhiscent à maturité: oui"), sheet.group(RecogniseGroupKind.FRUITS)?.lines?.read())
        assertEquals(
            listOf(RecogniseGroupKind.HABIT, RecogniseGroupKind.LEAVES, RecogniseGroupKind.FLOWERS, RecogniseGroupKind.FRUITS),
            sheet.recognise?.groups?.map { it.kind },
        )
    }

    @Test
    fun theRecogniseSectionAlsoShowsTheHeight() {
        assertEquals(SheetLine("Hauteur maximale", "Up to 80 cm", verified = true, sources = listOf(FLORA)), sheet.recognise?.height)
    }

    @Test
    fun aLineKeepsWhatTheSourcesSheetNeeds() {
        val stature = sheet.group(RecogniseGroupKind.HABIT)!!.lines[1]
        val hairType = sheet.group(RecogniseGroupKind.HABIT)!!.lines[3]

        assertEquals(SheetLine("Stature", "érigée, couchée puis redressée", verified = true, sources = listOf(FLORA)), stature)
        assertEquals(SheetLine("Type de pilosité", "hispide", verified = false, sources = emptyList()), hairType)
    }

    @Test
    fun theLookAlikesKeepTheirNameTheirDifferenceAndTheirTaxon() {
        val lookAlikes = sheet.recognise!!.lookAlikes

        assertEquals(listOf("Papaver dubium", "Papaver gr. argemone"), lookAlikes.map { it.name })
        assertEquals(listOf("Capsule allongée, pétales plus pâles", null), lookAlikes.map { it.description })
        assertEquals(listOf("4C6PM", null), lookAlikes.map { it.taxonId })
        assertEquals(SheetLine("Nom scientifique", "Papaver dubium", verified = true, sources = emptyList()), lookAlikes.first().line)
    }

    @Test
    fun theSeasonsAreMonthsFrom1To12ReadFromTheOptionKeys() {
        val season = assertNotNull(sheet.season)

        assertEquals(setOf(5, 6, 7, 8), season.flowerMonths)
        assertEquals(setOf(7, 8, 9, 10), season.fruitMonths)
        assertEquals("Saison de floraison", season.flowering?.label)
        assertEquals(true, season.flowering?.verified)
        assertEquals(listOf(FLORA), season.flowering?.sources)
        assertEquals(false, season.fruiting?.verified)
    }

    @Test
    fun whereToFindItHasOneLinePerValueAndTheSoilOnOneLine() {
        assertEquals(
            listOf(
                "Habitats préférentiels: Champs, friches et bords de chemins",
                "Amplitude altitudinale (mètres): From 0 to 1,700 m",
                "Indigénat en France métropolitaine: indigène",
                "Lumière: 7 - héliophile",
                "Soil: Réaction (pH): 7 - basophile; Humidité du sol: 4 - mésoxérophile; Richesse en azote (N): 6 - méso-eutrophile",
                "Système de pollinisation: insectes",
                "Dispersion: vent, gravité",
            ),
            sheet.whereToFind.read(),
        )
    }

    @Test
    fun theSoilLineIsVerifiedWhenItsThreeValuesAreAndNamesTheirSources() {
        val soil = sheet.whereToFind[4]

        assertTrue(soil.verified)
        assertEquals(listOf(FLORA, WEBSITE), soil.sources)
        assertEquals(listOf("Réaction (pH): 7 - basophile", "Humidité du sol: 4 - mésoxérophile", "Richesse en azote (N): 6 - méso-eutrophile"), soil.parts.read())
    }

    @Test
    fun goodToKnowHasTheToxicityWithItsSubFieldTheAllergyAndTheUses() {
        assertEquals(
            listOf(
                "Cette plante est-elle connue pour sa toxicité pour l'être humain ?: oui",
                "La plante est toxique au niveau: toute la plante",
                "Cette plante est-elle connue pour être allergisante ?: non",
                "Usages actuels et/ou passés: ornement, propriétés médicinales",
            ),
            sheet.goodToKnow.read(),
        )
    }

    @Test
    fun aUseWrittenAsTextUnderTheOtherOptionIsShownAfterTheUses() {
        val sheet = speciesSheet(
            description(
                choice(
                    "properties.usages", "Usages actuels et/ou passés", listOf(option("other", "autre")),
                    children = listOf(text("properties.usages.other", label = null, text = "Favorise la diversité des prairies.", openedBy = "other")),
                ),
            ),
            texts,
        )

        assertEquals(
            listOf("Usages actuels et/ou passés: autre", "Usages actuels et/ou passés: Favorise la diversité des prairies."),
            sheet.goodToKnow.read(),
        )
    }

    @Test
    fun theCountsAreThoseOfTheWholeDescription() {
        assertEquals(242, sheet.valueCount)
        assertEquals(185, sheet.verifiedCount)
        assertTrue(sheet.showsVerifiedValue)
    }

    @Test
    fun optionsAreListedByDecreasingWeightAndKeepTheOrderOfTheSchemaWhenEqual() {
        val sheet = speciesSheet(
            description(
                choice(
                    "ecology.reprod.dispersion", "Dispersion",
                    listOf(option("animals", "animaux", 0.1), option("wind", "vent", 0.45), option("water", "eau", 0.9), option("gravity", "gravité", 0.45)),
                ),
            ),
            texts,
        )

        assertEquals(listOf("Dispersion: eau, vent, gravité, animaux"), sheet.whereToFind.read())
    }

    @Test
    fun aGroupWithoutAValueIsAbsent() {
        val sheet = speciesSheet(
            description(
                group(
                    "morphology", "Description morphologique",
                    choice(
                        "morphology.vegetative.leaves", "Système foliaire", listOf(option("leaves", "feuilles")),
                        children = listOf(list(LEAF, item("$LEAF.type0", choice("$LEAF.type0.position", "Position", listOf(option("base", "basale")))))),
                    ),
                ),
            ),
            texts,
        )

        assertEquals(listOf(RecogniseGroupKind.LEAVES), sheet.recognise?.groups?.map { it.kind })
        assertNull(sheet.recognise?.height)
        assertEquals(emptyList(), sheet.recognise?.lookAlikes)
    }

    @Test
    fun aDescriptionWithoutAValueHasNoSection() {
        assertEquals(SpeciesSheet(), speciesSheet(description(), texts))
        assertFalse(SpeciesSheet().showsVerifiedValue)
    }

    @Test
    fun aSectionWithoutAValueIsAbsent() {
        val sheet = speciesSheet(
            description(range("morphology.outlook.maximal-height", "Hauteur maximale", 10.0, 60.0, "cm"), filled = 1),
            texts,
        )

        assertEquals(listOf("From 10 to 60 cm"), sheet.keyFacts.map { it.text })
        assertEquals(emptyList(), sheet.didYouKnow)
        assertNull(sheet.season)
        assertEquals(emptyList(), sheet.whereToFind)
        assertEquals(emptyList(), sheet.goodToKnow)
        assertEquals(emptyList(), sheet.recognise?.groups)
        assertFalse(sheet.showsVerifiedValue)
    }

    @Test
    fun floweringMonthsAloneGiveASeasonWithoutFruits() {
        val sheet = speciesSheet(
            description(choice("$FLOWER.season-flower", "Saison de floraison", months("march" to "mars", "april" to "avril", "september" to "septembre"))),
            texts,
        )

        assertEquals(setOf(3, 4, 9), sheet.season?.flowerMonths)
        assertNull(sheet.season?.fruiting)
        assertEquals(emptySet(), sheet.season?.fruitMonths)
    }

    @Test
    fun unknownPathsKindsAndKeysNeverFail() {
        val sheet = speciesSheet(
            description(
                group(
                    "novelty", null,
                    choice("novelty.field", null, listOf(option("x", null))),
                    DescriptionNode("novelty.shape", DescriptionNodeType.UNKNOWN, children = listOf(text("novelty.shape.text", "Texte", "…"))),
                    DescriptionNode("novelty.photo", DescriptionNodeType.FIELD, "Photo", kind = DescriptionFieldKind.UNKNOWN),
                ),
                choice("morphology.vegetative.type", "Type de plante", listOf(option("succulent", "succulente", 0.8), option("herbaceous", "herbacée", 0.2))),
                choice("morphology.life-mode.dev-type", "Type de développement", listOf(option("pluriannual", null))),
                choice("$FLOWER.season-flower", "Saison de floraison", listOf(option("spring", "printemps"), option("june", "juin"), option("13", null))),
                choice("$FLOWER.season-fruit", "Saison de fructification", listOf(option("autumn", "automne"))),
                choice("repartition.indigenous", "Indigénat", listOf(option("cryptogenic", null))),
                choice("properties.allergy", "Allergisante", emptyList()),
                text("properties.anecdote", "Anecdote", "   "),
                text("ecology.preferences.ph", "Réaction (pH)", "neutre"),
                range("properties.usages", "Usages", 1.0, 2.0, null),
                list(LOOK_ALIKE, item("$LOOK_ALIKE.type0", text("$LOOK_ALIKE.type0.description", "Description", "Sans nom"))),
            ),
            texts,
        )

        assertEquals(listOf("Succulente pluriannual", "Cryptogenic"), sheet.keyFacts.map { it.text })
        assertEquals(setOf(6), sheet.season?.flowerMonths)
        assertNull(sheet.season?.fruiting)
        assertEquals(emptyList(), sheet.didYouKnow)
        assertEquals(listOf("Indigénat: cryptogenic", "Soil: Réaction (pH): neutre"), sheet.whereToFind.read())
        assertEquals(listOf("Usages: From 1 to 2"), sheet.goodToKnow.read())
        assertNull(sheet.recognise)
    }

    @Test
    fun aTypeWithoutADevelopmentTypeIsShownAlone() {
        val sheet = speciesSheet(description(choice("morphology.vegetative.type", "Type de plante", listOf(option("woody", "ligneuse")), verified = true)), texts)

        assertEquals(listOf("Ligneuse"), sheet.keyFacts.map { it.text })
        assertEquals(SheetLine("Type de plante", "ligneuse", verified = true, sources = emptyList()), sheet.keyFacts.single().line)
    }

    @Test
    fun theTypeFactFollowsTheOptionOfHighestWeight() {
        val sheet = speciesSheet(
            description(
                choice("morphology.vegetative.type", "Type de plante", listOf(option("woody", "ligneuse", 0.2), option("herbaceous", "herbacée", 0.8))),
                choice("morphology.life-mode.dev-type", "Type de développement", listOf(option("annual", "annuelle", 0.3), option("perennial", "vivace", 0.7))),
            ),
            texts,
        )

        assertEquals(listOf("Perennial herb"), sheet.keyFacts.map { it.text })
        assertFalse(sheet.keyFacts.single().line.verified)
    }

    @Test
    fun aSoilLineWithOneUnverifiedValueIsNotVerified() {
        val sheet = speciesSheet(
            description(
                choice("ecology.preferences.ph", "Réaction (pH)", listOf(option("7", "7 - basophile")), verified = true),
                choice("ecology.preferences.nitrogen", "Richesse en azote (N)", listOf(option("6", "6 - méso-eutrophile"))),
            ),
            texts,
        )

        assertEquals(listOf("Soil: Réaction (pH): 7 - basophile; Richesse en azote (N): 6 - méso-eutrophile"), sheet.whereToFind.read())
        assertFalse(sheet.whereToFind.single().verified)
        assertTrue(sheet.showsVerifiedValue)
    }
}
