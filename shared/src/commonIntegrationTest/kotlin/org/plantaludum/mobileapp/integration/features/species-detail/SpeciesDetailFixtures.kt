package org.plantaludum.mobileapp.integration.features.`species-detail`

import org.plantaludum.mobileapp.integration.harness.taxonJson

internal const val COQUELICOT = "4C6QK"
internal const val COQUELICOT_NAME = "Coquelicot"
internal const val COQUELICOT_FAMILY = "Papaveraceae"
internal const val COQUELICOT_SCIENTIFIC_NAME = "Papaver rhoeas L."
internal const val COQUELICOT_CANONICAL_NAME = "Papaver rhoeas"

// The API serves the vernacular name without a capital first letter, which the app adds.
internal val COQUELICOT_TAXON = taxonJson(
    taxonId = COQUELICOT,
    scientificName = COQUELICOT_SCIENTIFIC_NAME,
    canonicalName = COQUELICOT_CANONICAL_NAME,
    vernacularName = "coquelicot",
    order = "Ranunculales",
    family = COQUELICOT_FAMILY,
    genus = "Papaver",
)

internal const val LIGHT_LABEL = "Lumière"
internal const val LIGHT_SOURCE = "https://www.tela-botanica.org/bdtfx-nn-47284"
internal const val DESCRIPTION_VALUES = 242
internal const val DESCRIPTION_VERIFIED_VALUES = 185

private const val FLOWER = "morphology.reproductive.flower"
private const val LOOK_ALIKE = "not-confuse.confusion-threat.yes"
private const val BOOK = """{"kind":"ISBN","reference":"9782410013184"}"""

private fun node(path: String, type: String, children: List<String>, more: String = "") =
    """{"path":"$path","key":"${path.substringAfterLast('.')}","type":"$type"$more,"children":[${children.joinToString(",")}]}"""

private fun group(path: String, label: String, vararg children: String) = node(path, "GROUP", children.toList(), ""","label":"$label"""")

private fun field(path: String, label: String, kind: String, value: String, verified: Boolean = false, sources: String = "", unit: String? = null) =
    node(
        path, "FIELD", emptyList(),
        ""","label":"$label","kind":"$kind","value":$value,"verified":$verified,"sources":[$sources]""" + unit?.let { ""","unit":"$it"""" }.orEmpty(),
    )

private fun choice(path: String, label: String, vararg options: Pair<String, String>, verified: Boolean = false, sources: String = "") = field(
    path, label, "MULTIPLE_CHOICE",
    """{"options":[${options.joinToString(",") { (key, optionLabel) -> """{"key":"$key","label":"$optionLabel","weight":1.0}""" }}]}""",
    verified, sources,
)

private fun text(path: String, label: String, text: String, verified: Boolean = false) = field(path, label, "TEXT", """{"text":"$text"}""", verified)

private fun range(path: String, label: String, max: Double, unit: String) =
    field(path, label, "RANGE", """{"min":0.0,"max":$max}""", verified = true, sources = BOOK, unit = unit)

/**
 * A description that fills every section of the species detail, with the French labels that the
 * API serves: a verified flowering season taken from a book, an unverified light taken from a
 * website, and a look-alike that the referential holds.
 */
internal val COQUELICOT_DESCRIPTION =
    """{"taxonId":"$COQUELICOT","filledCount":$DESCRIPTION_VALUES,"verifiedCount":$DESCRIPTION_VERIFIED_VALUES,"sections":[""" +
        listOf(
            group(
                "morphology", "Description morphologique",
                choice("morphology.life-mode.dev-type", "Type de développement", "annual" to "annuelle", verified = true),
                range("morphology.outlook.maximal-height", "Hauteur maximale", 80.0, "cm"),
                choice("morphology.vegetative.type", "Type de plante", "herbaceous" to "herbacée", verified = true),
                choice("morphology.vegetative.type.herbaceous.stature", "Stature", "erect" to "érigée"),
                choice("morphology.vegetative.leaves.phyllotaxy", "Phyllotaxie", "alternate" to "alterne"),
                choice("$FLOWER.inflorescence.colour", "Couleur des fleurs", "red" to "rouge"),
                choice("$FLOWER.fruit.kind", "Type de fruit", "capsule" to "capsule"),
                choice(
                    "$FLOWER.season-flower", "Saison de floraison", "may" to "mai", "june" to "juin", "july" to "juillet", "august" to "août",
                    verified = true, sources = BOOK,
                ),
                choice("$FLOWER.season-fruit", "Saison de fructification", "july" to "juillet", "august" to "août"),
            ),
            group(
                "ecology", "Écologie",
                text("ecology.habitat.preferred-habitat", "Habitats préférentiels", "Champs, friches et bords de chemins"),
                range("ecology.habitat.amplitude", "Altitude", 1700.0, "m"),
                choice("ecology.preferences.light", LIGHT_LABEL, "full-sun" to "plein soleil", sources = """{"kind":"URL","reference":"$LIGHT_SOURCE"}"""),
            ),
            group("repartition", "Répartition", choice("repartition.indigenous", "Indigénat", "indigenous" to "indigène", verified = true)),
            group(
                "properties", "Propriétés",
                text("properties.anecdote", "Anecdote", "Originaire d'Orient, le coquelicot a suivi les céréales.", verified = true),
                text("properties.property", "Propriétés", "Cousin du pavot, il contient peu d'alcaloïdes."),
                text("properties.usages", "Usages", "Ornement et décoration"),
            ),
            group(
                "not-confuse", "Confusions",
                node(
                    LOOK_ALIKE, "LIST",
                    listOf(
                        node(
                            "$LOOK_ALIKE.type0", "ITEM",
                            listOf(
                                field("$LOOK_ALIKE.type0.name", "Nom de l'espèce", "TAXON_NAME", """{"name":"Papaver dubium","taxonId":"6SDQP"}"""),
                                text("$LOOK_ALIKE.type0.description", "Différences", "Pétales plus pâles, capsule allongée."),
                            ),
                        ),
                    ),
                ),
            ),
        ).joinToString(",") + "]}"
