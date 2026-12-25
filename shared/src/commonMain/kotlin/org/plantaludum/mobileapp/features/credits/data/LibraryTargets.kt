package org.plantaludum.mobileapp.features.credits.data

/**
 * The names of the Kotlin targets that the running app can be built for, as the build writes
 * them in the list of libraries. A target added to `shared/build.gradle.kts` must be added to
 * the set of its platform.
 */
internal expect val platformLibraryTargets: Set<String>
