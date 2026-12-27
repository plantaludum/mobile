rootProject.name = "Plantaludum"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gitHubPackages(repository = "api", group = "org.plantaludum")
        gitHubPackages(repository = "gbif-api-kotlin-sdk", group = "org.plantaludum.gbif")
    }
}

fun RepositoryHandler.gitHubPackages(repository: String, group: String) = maven {
    url = uri("https://maven.pkg.github.com/plantaludum/$repository")
    credentials {
        username = providers.gradleProperty("gpr.user").orNull ?: System.getenv("GITHUB_ACTOR")
        password = providers.gradleProperty("gpr.key").orNull ?: System.getenv("GITHUB_TOKEN")
    }
    mavenContent { includeGroup(group) }
}

include(":androidApp")
include(":shared")

val apiSdkSources = settingsDir.resolve("../api/sdk").normalize()
val apiSdkOption = providers.gradleProperty("plantaludum.api.sdk").orNull
require(apiSdkOption == null || apiSdkOption == "published") {
    "plantaludum.api.sdk=$apiSdkOption is not supported: the only accepted value is 'published'."
}

if (apiSdkOption == null && apiSdkSources.resolve("settings.gradle.kts").isFile) {
    // Gradle substitutes the published module with these sources, whatever version the catalog names.
    includeBuild(apiSdkSources)
    logger.lifecycle("API SDK: sources of $apiSdkSources")
} else {
    // A settings script cannot read the version catalog that Gradle generates from this file.
    val apiSdkVersion = Regex("""^plantaludum-apiSdk\s*=\s*"(.+)"""", RegexOption.MULTILINE)
        .find(settingsDir.resolve("gradle/libs.versions.toml").readText())
        ?.groupValues?.get(1)
        ?: error("gradle/libs.versions.toml does not name the version plantaludum-apiSdk.")
    logger.lifecycle("API SDK: published version $apiSdkVersion")
}
