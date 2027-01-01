package org.plantaludum.mobileapp.features.`species-detail`

import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`species-detail`.domain.ChosenOption
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionFieldKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNode
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionNodeType
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSource
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionSourceKind
import org.plantaludum.mobileapp.features.`species-detail`.domain.DescriptionValue
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesClassification
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRead
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailRepository
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailResult
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhoto
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesPhotosPage
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesTaxon
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularName
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup

internal const val COQUELICOT_ID = "4C6QK"

internal val FLORA_BOOK = DescriptionSource(DescriptionSourceKind.ISBN, "9782410013184")
internal val TELA_WEBSITE = DescriptionSource(DescriptionSourceKind.URL, "https://www.tela-botanica.org/bdtfx-nn-47284")

internal fun <T> answered(value: T, fromDevice: Boolean = false): SpeciesDetailResult<T> = Result.Success(SpeciesDetailRead(value, fromDevice))

internal fun <T> failed(error: SpeciesDetailError = SpeciesDetailError.Other): SpeciesDetailResult<T> = Result.Error(error)

internal fun coquelicotTaxon(order: String? = "Ranunculales") = SpeciesTaxon(
    id = COQUELICOT_ID,
    scientificName = "Papaver rhoeas L.",
    canonicalName = "Papaver rhoeas",
    classification = SpeciesClassification(kingdom = "Plantae", order = order, family = "Papaveraceae", genus = "Papaver"),
    vernacularName = "coquelicot",
)

internal fun speciesPhoto(id: Long, locality: String? = "Provence-Alpes-Côte d'Azur") = SpeciesPhoto(
    id = id,
    imageUrl = "https://example.org/photo-$id.jpg",
    attributionText = "Adrian Matala — CC_BY_NC",
    licenseType = "CC_BY_NC",
    eventDate = "2026-04-12",
    countryCode = "FR",
    locality = locality,
)

/** The page [page] of a species with [total] photos: [count] photos whose ids follow those of the pages before. */
internal fun photosPage(count: Int, total: Long = count.toLong(), pending: Boolean = false, page: Int = 0) = SpeciesPhotosPage(
    items = (1..count).map { speciesPhoto(page * 20L + it) },
    page = page,
    size = 20,
    totalElements = total,
    totalPages = if (total == 0L) 0 else ((total - 1) / 20 + 1).toInt(),
    pending = pending,
)

internal fun nameGroup(language: String, vararg names: String) =
    VernacularNameGroup(language, names.mapIndexed { index, name -> VernacularName(name, preferred = index == 0) })

/** 23 names in 9 languages, French first. */
internal val coquelicotNames = listOf(
    nameGroup("fr", "Coquelicot", "Pavot coquelicot", "Ponceau"),
    nameGroup("en", "Common poppy", "Corn poppy", "Field poppy"),
    nameGroup("de", "Klatschmohn", "Klatschrose", "Feuerblume"),
    nameGroup("es", "Amapola", "Ababol", "Rosella"),
    nameGroup("it", "Papavero comune", "Rosolaccio", "Papavero selvatico"),
    nameGroup("nl", "Grote klaproos", "Klaproos"),
    nameGroup("pt", "Papoila", "Papoula"),
    nameGroup("sv", "Kornvallmo", "Vallmo"),
    nameGroup("zxx", "Mak polny", "Mak"),
)

internal fun groupNode(path: String, label: String?, vararg children: DescriptionNode, openedBy: String? = null) =
    DescriptionNode(path, DescriptionNodeType.GROUP, label, openedBy, children = children.toList())

internal fun listNode(path: String, vararg items: DescriptionNode) =
    DescriptionNode(path, DescriptionNodeType.LIST, label = null, children = items.toList())

internal fun itemNode(path: String, vararg children: DescriptionNode) =
    DescriptionNode(path, DescriptionNodeType.ITEM, label = null, children = children.toList())

internal fun choiceField(
    path: String,
    label: String,
    vararg options: Pair<String, String>,
    verified: Boolean = false,
    sources: List<DescriptionSource> = emptyList(),
    children: List<DescriptionNode> = emptyList(),
) = DescriptionNode(
    path, DescriptionNodeType.FIELD, label, null, DescriptionFieldKind.MULTIPLE_CHOICE, null,
    DescriptionValue.Choice(options.map { (key, optionLabel) -> ChosenOption(key, optionLabel, 1.0) }), sources, verified, children,
)

internal fun rangeField(path: String, label: String, min: Double, max: Double, unit: String, verified: Boolean = false, sources: List<DescriptionSource> = emptyList()) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, null, DescriptionFieldKind.RANGE, unit, DescriptionValue.Range(min, max), sources, verified)

internal fun textField(path: String, label: String, text: String, verified: Boolean = false, sources: List<DescriptionSource> = emptyList()) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, null, DescriptionFieldKind.TEXT, null, DescriptionValue.Text(text), sources, verified)

internal fun taxonNameField(path: String, label: String, name: String, taxonId: String?) =
    DescriptionNode(path, DescriptionNodeType.FIELD, label, null, DescriptionFieldKind.TAXON_NAME, null, DescriptionValue.TaxonName(name, taxonId))

internal fun speciesDescription(vararg sections: DescriptionNode, filled: Int = 0, verified: Int = 0) =
    SpeciesDescription(COQUELICOT_ID, filled, verified, sections.toList())

internal val noDescription = speciesDescription()

private const val FLOWERS = "morphology.reproductive.flower.inflorescence"
private const val LOOK_ALIKES = "not-confuse.confusion-threat.yes"

private fun lookAlike(index: Int, name: String, taxonId: String?, difference: String?) = itemNode(
    "$LOOK_ALIKES.type$index",
    *listOfNotNull(
        taxonNameField("$LOOK_ALIKES.type$index.name", "Nom de l'espèce", name, taxonId),
        difference?.let { textField("$LOOK_ALIKES.type$index.description", "Différences", it) },
    ).toTypedArray(),
)

/**
 * A description of the Coquelicot that fills every section of the detail, with French labels:
 * nine values about the flowers, one about the leaves, none about the fruits, a look-alike in the
 * referential and one outside, a verified flowering season taken from a book and an unverified
 * light taken from a website.
 */
internal val coquelicotDescription = speciesDescription(
    groupNode(
        "morphology", "Description morphologique",
        groupNode("morphology.life-mode", "Mode de vie", choiceField("morphology.life-mode.dev-type", "Type de développement", "annual" to "annuelle", verified = true)),
        groupNode("morphology.outlook", "Apparence générale", rangeField("morphology.outlook.maximal-height", "Hauteur maximale", 0.0, 80.0, "cm", verified = true, sources = listOf(FLORA_BOOK))),
        choiceField(
            "morphology.vegetative.type", "Type de plante", "herbaceous" to "herbacée", verified = true,
            children = listOf(
                choiceField("morphology.vegetative.type.herbaceous.stature", "Stature", "erect" to "érigée", verified = true, sources = listOf(FLORA_BOOK)),
                choiceField("morphology.vegetative.type.herbaceous.hair", "Tige poilue", "yes" to "oui"),
            ),
        ),
        groupNode("morphology.vegetative.leaves", "Système foliaire", choiceField("morphology.vegetative.leaves.phyllotaxy", "Phyllotaxie", "alternate" to "alterne")),
        groupNode(
            FLOWERS, "Fleurs et inflorescences",
            *(1..9).map { textField("$FLOWERS.value$it", "Fleur $it", "valeur $it", verified = it == 1) }.toTypedArray(),
        ),
        choiceField(
            "morphology.reproductive.flower.season-flower", "Saison de floraison",
            "may" to "mai", "june" to "juin", "july" to "juillet", "august" to "août", verified = true, sources = listOf(FLORA_BOOK),
        ),
        choiceField(
            "morphology.reproductive.flower.season-fruit", "Saison de fructification",
            "july" to "juillet", "august" to "août", "september" to "septembre", "october" to "octobre",
        ),
    ),
    groupNode(
        "ecology", "Écologie",
        textField("ecology.habitat.preferred-habitat", "Habitats préférentiels", "Champs, friches et bords de chemins"),
        rangeField("ecology.habitat.amplitude", "Altitude", 0.0, 1700.0, "m", verified = true, sources = listOf(FLORA_BOOK)),
        choiceField("ecology.preferences.light", "Lumière", "full-sun" to "plein soleil", sources = listOf(TELA_WEBSITE)),
        choiceField("ecology.preferences.ph", "Réaction du sol", "neutral" to "neutre"),
        choiceField("ecology.reprod.pollination", "Pollinisation", "insects" to "par les insectes"),
    ),
    groupNode("repartition", "Répartition", choiceField("repartition.indigenous", "Indigénat", "indigenous" to "indigène", verified = true)),
    groupNode(
        "properties", "Propriétés",
        textField("properties.anecdote", "Anecdote", "Originaire d'Orient, le coquelicot a suivi les céréales.", verified = true, sources = listOf(FLORA_BOOK)),
        textField("properties.property", "Propriétés", "Cousin du pavot, il contient peu d'alcaloïdes."),
        textField("properties.usages", "Usages", "Ornement et décoration", verified = true),
    ),
    groupNode(
        "not-confuse", "Confusions",
        listNode(
            LOOK_ALIKES,
            lookAlike(0, "Papaver dubium", "6SDQP", "Pétales plus pâles, capsule allongée."),
            lookAlike(1, "Papaver argemone", null, null),
        ),
    ),
    filled = 242,
    verified = 185,
)

/** Answers each read with the next answer of its queue; the last answer of a queue is repeated. */
internal class FakeSpeciesDetailRepository(
    taxon: List<SpeciesDetailResult<SpeciesTaxon>> = listOf(answered(coquelicotTaxon())),
    names: List<SpeciesDetailResult<List<VernacularNameGroup>>> = listOf(answered(coquelicotNames)),
    description: List<SpeciesDetailResult<SpeciesDescription>> = listOf(answered(coquelicotDescription)),
    photos: List<SpeciesDetailResult<SpeciesPhotosPage>> = listOf(answered(photosPage(20, total = 24))),
    /** Virtual time that the photos read takes, as when the API waits for a fetch. */
    private val photosDelayMs: Long = 0,
    /** Answers of the pages after the first one, in the order they are asked. */
    nextPages: List<SpeciesDetailResult<SpeciesPhotosPage>> = emptyList(),
) : SpeciesDetailRepository {
    private val taxonAnswers = taxon.toMutableList()
    private val namesAnswers = names.toMutableList()
    private val descriptionAnswers = description.toMutableList()
    private val photosAnswers = photos.toMutableList()
    private val nextPagesAnswers = nextPages.toMutableList()

    var taxonReads = 0
    var namesReads = 0
    var descriptionReads = 0
    var photosReads = 0

    /** Indexes of the pages after the first one that were asked, in order. */
    val nextPageReads = mutableListOf<Int>()

    private fun <T> MutableList<T>.next(): T = if (size > 1) removeAt(0) else single()

    override suspend fun taxon(taxonId: String): SpeciesDetailResult<SpeciesTaxon> {
        taxonReads++
        return taxonAnswers.next()
    }

    override suspend fun vernacularNames(taxonId: String): SpeciesDetailResult<List<VernacularNameGroup>> {
        namesReads++
        return namesAnswers.next()
    }

    override suspend fun description(taxonId: String): SpeciesDetailResult<SpeciesDescription> {
        descriptionReads++
        return descriptionAnswers.next()
    }

    override suspend fun photos(taxonId: String): SpeciesDetailResult<SpeciesPhotosPage> {
        photosReads++
        if (photosDelayMs > 0) kotlinx.coroutines.delay(photosDelayMs)
        return photosAnswers.next()
    }

    override suspend fun photosPage(taxonId: String, page: Int): SpeciesDetailResult<SpeciesPhotosPage> {
        if (page == 0) return photos(taxonId)
        nextPageReads += page
        return nextPagesAnswers.next()
    }
}
