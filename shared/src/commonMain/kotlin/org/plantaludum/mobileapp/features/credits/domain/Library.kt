package org.plantaludum.mobileapp.features.credits.domain

/** An open-source library that the installed app ships. Its texts stay in their original language. */
data class Library(
    /** Stable identifier of the library in the list, used to open its detail. */
    val id: String,
    val name: String,
    val version: String?,
    /** The names of its licences, joined when it has several. Null when it declares none. */
    val licenseName: String?,
    /** Null when the text of the licence is not known. */
    val licenseText: String?,
    /** An `http` or `https` address, or null. */
    val website: String?,
)
