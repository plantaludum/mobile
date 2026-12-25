package org.plantaludum.mobileapp.features.credits.domain

/** Sources asked for in one request of the "Photo credits and licences" page. */
const val PHOTO_SOURCES_PAGE_SIZE = 50

/**
 * A GBIF dataset that photos of the app come from. Only [datasetKey] and [url] are always known:
 * the server lists a dataset before it has read its information.
 */
data class PhotoSource(
    val datasetKey: String,
    val title: String?,
    val publisher: String?,
    /** Licence code of the API (`CC_BY_NC`), or null when the licence is not one the app names. */
    val licenseType: String?,
    /** The address to open: the DOI of the dataset, or its page on GBIF. */
    val url: String,
)

data class PhotoSourcePage(val sources: List<PhotoSource>, val totalPages: Int)
