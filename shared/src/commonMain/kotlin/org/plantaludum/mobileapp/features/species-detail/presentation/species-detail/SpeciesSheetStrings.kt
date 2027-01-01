package org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.RangeTexts
import org.plantaludum.mobileapp.core.i18n.formatNumber
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.number_decimal
import plantaludum.shared.generated.resources.number_thousands
import plantaludum.shared.generated.resources.species_fact_annual_herb
import plantaludum.shared.generated.resources.species_fact_biennial_herb
import plantaludum.shared.generated.resources.species_fact_perennial_herb
import plantaludum.shared.generated.resources.species_fact_woody_perennial
import plantaludum.shared.generated.resources.species_labelled_value
import plantaludum.shared.generated.resources.species_line_soil
import plantaludum.shared.generated.resources.species_range_between
import plantaludum.shared.generated.resources.species_range_up_to
import plantaludum.shared.generated.resources.species_value_with_unit

/** The texts of [speciesSheet] in the language of the app. */
@Composable
fun speciesSheetTexts(): SpeciesSheetTexts {
    val thousands = stringResource(Res.string.number_thousands)
    val decimal = stringResource(Res.string.number_decimal)
    val withUnit = stringResource(Res.string.species_value_with_unit)
    val upTo = stringResource(Res.string.species_range_up_to)
    val between = stringResource(Res.string.species_range_between)
    val labelledValue = stringResource(Res.string.species_labelled_value)
    val soil = stringResource(Res.string.species_line_soil)
    val typeFacts = mapOf(
        PlantTypeFact.ANNUAL_HERB to stringResource(Res.string.species_fact_annual_herb),
        PlantTypeFact.BIENNIAL_HERB to stringResource(Res.string.species_fact_biennial_herb),
        PlantTypeFact.PERENNIAL_HERB to stringResource(Res.string.species_fact_perennial_herb),
        PlantTypeFact.WOODY_PERENNIAL to stringResource(Res.string.species_fact_woody_perennial),
    )
    return remember(thousands, decimal, withUnit, upTo, between, labelledValue, soil, typeFacts) {
        SpeciesSheetTexts(
            typeFact = typeFacts::getValue,
            range = RangeTexts(
                number = { formatNumber(it, { before, after -> thousands.with(before, after) }, { whole, fraction -> decimal.with(whole, fraction) }) },
                withUnit = { number, unit -> withUnit.with(number, unit) },
                upTo = { max -> upTo.with(max) },
                between = { min, max -> between.with(min, max) },
            ),
            soilLabel = soil,
            labelledValue = { label, value -> labelledValue.with(label, value) },
        )
    }
}

/** The pattern is read unformatted, so that it can be filled outside a composition. */
private fun String.with(first: String, second: String = ""): String = replace("%1\$s", first).replace("%2\$s", second)
