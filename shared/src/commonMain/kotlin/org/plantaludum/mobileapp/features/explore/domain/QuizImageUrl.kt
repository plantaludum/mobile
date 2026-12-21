package org.plantaludum.mobileapp.features.explore.domain

/**
 * iNaturalist open-data still photos: `.../photos/<id>/original.jpg`. The same key also
 * serves `square|small|medium|large`, under the extension of the original only: `large.jpg`
 * of an `original.jpeg` is a 404.
 */
private val INATURALIST_ORIGINAL_PHOTO = Regex(
    pattern = """^(https://inaturalist-open-data\.s3\.amazonaws\.com/photos/\d+/)original(\.jpe?g)$""",
    option = RegexOption.IGNORE_CASE,
)

/**
 * The URL to request for a preview image.
 *
 * iNaturalist open-data originals are multi-megabyte files (1–3 MB measured on the seeded
 * feed, up to 5.6 s to download) for a 223 dp card; the `large` rendition (~1024 px, a few
 * hundred kB) is plenty and keeps the carousel responsive. Applied at display time so the
 * taxon cache's older `original.jpg` URLs benefit too. Every other source is untouched: we
 * only rewrite a pattern we know to have renditions.
 */
internal fun displayImageUrl(url: String): String =
    INATURALIST_ORIGINAL_PHOTO.replace(url) { match -> "${match.groupValues[1]}large${match.groupValues[2]}" }
