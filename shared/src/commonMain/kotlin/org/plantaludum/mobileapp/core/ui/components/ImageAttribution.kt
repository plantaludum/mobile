package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_image_attribution

/**
 * Ordered longest token first: `CC_BY_NC_SA` contains `CC_BY_NC`, which contains `CC_BY`.
 * Values are the server enum names (`LicenseType.name`), not display strings. `UNKNOWN` maps
 * to nothing: an unknown licence is not worth a line, and the API already omits it from
 * `attributionText` (api `d29d425`).
 */
private val LICENCE_LABELS: List<Pair<String, String>> = listOf(
    "ALL_RIGHTS_RESERVED" to "©",
    "CC_BY_NC_SA" to "CC BY-NC-SA",
    "CC_BY_NC" to "CC BY-NC",
    "CC_BY_SA" to "CC BY-SA",
    "UNKNOWN" to "",
    "CC_BY" to "CC BY",
    "CC0" to "CC0",
)

/** A trailing `<dash> UNKNOWN`, em dash (U+2014), en dash (U+2013) or hyphen. */
private val UNKNOWN_SUFFIX = Regex("""\s*[\u2014\u2013-]\s*UNKNOWN\s*$""")

/**
 * GBIF attribution/licence line for a remote image.
 *
 * The API's `attributionText` already embeds the licence as its raw enum name
 * (`"Alexpttnt — CC_BY_NC"`) and its `licenseType` repeats it, so [attributionLabel] keeps a
 * single source and only falls back to the licence when the attribution text is missing.
 * Both go through [humanizeLicence], which renders the readable short name
 * (`"Alexpttnt — CC BY-NC"`) without changing the API, the SDK, the cache or the contract.
 */
@Composable
fun ImageAttribution(
    attributionText: String?,
    licenseType: String?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val attribution = attributionLabel(attributionText, licenseType) ?: return

    Text(
        text = stringResource(Res.string.feed_image_attribution, attribution),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier.padding(horizontal = 16.dp),
    )
}

/** The text after "Photo: " for one preview, or null when neither field carries anything. */
internal fun attributionLabel(attributionText: String?, licenseType: String?): String? =
    humanizeLicence(
        attributionText?.takeIf { it.isNotBlank() }
            ?: licenseType?.takeIf { it.isNotBlank() },
    )

/**
 * Renders an attribution/licence string with readable licence names.
 *
 * 1. drops a trailing `— UNKNOWN` (so a stale API still reads "Ed Dolphin");
 * 2. replaces known enum tokens, longest first (`CC_BY_NC_SA` → `CC BY-NC-SA`);
 * 3. falls back to underscores → spaces for a value we do not know yet (`CC_BY_4_0` →
 *    `CC BY 4 0`, the example in the OpenAPI spec), so no underscore is ever displayed;
 * 4. returns null when nothing is left (`UNKNOWN` alone).
 *
 * Idempotent: an already-humanized value (`CC BY-NC`) contains no token and is unchanged.
 */
internal fun humanizeLicence(text: String?): String? {
    if (text == null) return null

    var result = text.replace(UNKNOWN_SUFFIX, "").trim()
    if (result.isEmpty()) return null

    LICENCE_LABELS.forEach { (token, label) -> result = result.replace(token, label) }
    return result.replace('_', ' ').trim().ifEmpty { null }
}
