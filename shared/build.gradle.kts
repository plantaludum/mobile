import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.BOOLEAN
import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING
import groovy.json.JsonOutput
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.Family

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.jetbrains.kotlin.serialization)

    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)

    alias(libs.plugins.buildkonfig)

    alias(libs.plugins.aboutLibraries)
}

/** A Swift package linked into the iOS framework, as it is listed on the Libraries page. */
data class SwiftPackage(
    val name: String,
    val repositoryUrl: String,
    val version: String,
    // A Swift package does not publish its licence in a form Gradle can read.
    val spdxLicenseId: String,
    val products: List<String>,
)

// The one place where the Swift packages are declared: `swiftPMDependencies {}` and the list of
// libraries shown in the app are both built from it.
val swiftPackages = listOf(
    SwiftPackage(
        name = "AppAuth for iOS",
        repositoryUrl = "https://github.com/openid/AppAuth-iOS.git",
        version = libs.versions.appauth.ios.get(),
        spdxLicenseId = "Apache-2.0",
        products = listOf("AppAuth"),
    ),
)

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            // Module name imported from Swift (`import Shared`).
            baseName = "Shared"

            // Static, because the SwiftPM import does not support every case of a dynamic
            // Kotlin/Native framework.
            isStatic = true
            linkerOpts.add("-lsqlite3")
        }
    }
    
    androidLibrary {
       namespace = "org.plantaludum.mobileapp.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
    
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       // AppAuth's library manifest declares `${appAuthRedirectScheme}`; only :androidApp fills
       // it, so the shared module takes AppAuth as compileOnly (see androidMain deps) and the
       // host-test manifest merge stays clean.
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    
    applyDefaultHierarchyTemplate()
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)

            implementation(libs.androidx.room.sqlite.wrapper)

            implementation(libs.koin.android)
            implementation(libs.koin.androidx.compose)

            implementation(libs.ktor.client.okhttp)

            // compileOnly: AppAuth is an Android app-level concern (its manifest declares the
            // redirect-scheme placeholder that only :androidApp fills); :androidApp provides it
            // at runtime. Keeps the shared library's host-test manifest merge clean.
            compileOnly(libs.openid.appauth)
        }
        getByName("androidHostTest").dependencies {
            // On Android, AboutLibraries reads its file with the org.json of the platform, which
            // the host has as stubs only.
            implementation(libs.json)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.aboutlibraries.core)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            implementation(libs.jetbrains.compose.navigation)

            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.androidx.datastore.preferences.core)

            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            api(libs.koin.core)

            implementation(libs.bundles.ktor)
            implementation(libs.bundles.coil)

            implementation(libs.lucide.compose)

            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            implementation(libs.plantaludum.gbif.sdk)
            implementation(libs.plantaludum.api.sdk)

            implementation(libs.kermit)

            implementation(libs.posthog.kmp)

            implementation(project.dependencies.platform("org.kotlincrypto.hash:bom:0.8.0"))
            implementation(libs.kotlincrypto.sha2)

        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        val commonIntegrationTest by creating {
            dependsOn(commonTest.get())
            dependencies {
                implementation(libs.compose.uiTest)
                implementation(libs.coil.test)
            }
        }
        iosTest.get().dependsOn(commonIntegrationTest)
        getByName("androidDeviceTest") {
            dependsOn(commonIntegrationTest)
            dependencies {
                implementation(libs.androidx.testRunner)
                implementation(libs.androidx.compose.uiTestManifest)
            }
        }
    }

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    swiftPMDependencies {
        iosMinimumDeploymentTarget.set("15.0")

        swiftPackages.forEach { swiftPackage ->
            // An exact version, so that a refresh of the lock file cannot move a package.
            swiftPackage(
                url = url(swiftPackage.repositoryUrl),
                version = exact(swiftPackage.version),
                products = swiftPackage.products.map { product(it) },
            )
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)

    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
}

/**
 * Writes one AboutLibraries library definition per Swift package, because the plugin reads Gradle
 * dependencies only.
 */
abstract class WriteSwiftPackageLibraries : DefaultTask() {
    /** JSON definition of each package, keyed by its file name. */
    @get:Input
    abstract val definitions: MapProperty<String, String>

    @get:OutputDirectory
    abstract val configDirectory: DirectoryProperty

    @TaskAction
    fun write() {
        val libraries = configDirectory.get().dir("libraries").asFile
        libraries.deleteRecursively()
        libraries.mkdirs()
        definitions.get().forEach { (fileName, definition) ->
            libraries.resolve(fileName).writeText(definition)
        }
    }
}

val writeSwiftPackageLibraries by tasks.registering(WriteSwiftPackageLibraries::class) {
    val iosTargets = kotlin.targets.withType<KotlinNativeTarget>()
        .filter { it.konanTarget.family == Family.IOS }
        .map { it.targetName }
        .sorted()
    definitions.set(
        swiftPackages.associate { swiftPackage ->
            val repository = swiftPackage.repositoryUrl.removeSuffix(".git")
            val id = repository.substringAfterLast('/')
            "$id.json" to JsonOutput.prettyPrint(
                JsonOutput.toJson(
                    mapOf(
                        "uniqueId" to "swiftpm:$id",
                        "artifactVersion" to swiftPackage.version,
                        "name" to swiftPackage.name,
                        "website" to repository,
                        "licenses" to listOf(swiftPackage.spdxLicenseId),
                        "targets" to iosTargets,
                    ),
                ),
            )
        },
    )
    configDirectory.set(layout.buildDirectory.dir("aboutLibraries/config"))
}

val composeResourceFiles = "src/commonMain/composeResources/files"

aboutLibraries {
    collect {
        configPath.set(writeSwiftPackageLibraries.flatMap { it.configDirectory })
        includeTargets = true

        // The plugin keeps the `*CompileClasspath` and `*RuntimeClasspath` configurations only,
        // which leaves out the `*CompileKlibraries` configurations of the iOS targets. `all` lifts
        // that rule, and the filter then keeps the configurations of the main compilation of each
        // target, so that build tools (KSP, the compiler plugins, lint) are not listed.
        all = true
        filterVariants.addAll(provider {
            kotlin.targets
                .filter { it.platformType != KotlinPlatformType.common }
                .flatMap { target ->
                    val main = target.compilations.getByName(KotlinCompilation.MAIN_COMPILATION_NAME)
                    listOfNotNull(
                        main.compileDependencyConfigurationName,
                        main.runtimeDependencyConfigurationName,
                    )
                }
        })
    }
    export {
        outputFile = file("$composeResourceFiles/aboutlibraries.json")
        prettyPrint = true
    }
}

// The list of libraries is not committed. Every task that reads the resources of `commonMain`
// waits for its export, so that a build cannot ship the list of an earlier build.
tasks.matching {
    it.name in setOf(
        "convertXmlValueResourcesForCommonMain",
        "copyNonXmlValueResourcesForCommonMain",
        "prepareComposeResourcesTaskForCommonMain",
        "generateResourceAccessorsForCommonMain",
    )
}.configureEach {
    dependsOn(tasks.named("exportLibraryDefinitions"))
}

room {
    schemaDirectory("$projectDir/schemas")
}

// Build-time configuration injected into a generated `BuildKonfig` object.
// Flavor is selected with `-Pbuildkonfig.flavor=prod` (default: dev, see gradle.properties).
//
// Dev defaults to :8081 because the local API usually needs a free port on the host
// (the first emulator-friendly port is :8080, often taken by another process). Run the
// API with `SERVER_PORT=8081 mvn -pl server spring-boot:run`; no build flag needed.
// `-Pplantaludum.api.baseUrl=…` still overrides the dev root for any other setup.
val devApiBaseUrlOverride = providers.gradleProperty("plantaludum.api.baseUrl").orNull

// Empty unless the build passes it, in every flavor, so that a build from the sources alone
// sends no usage statistics. It is a public project key, not a secret.
val analyticsKey = providers.gradleProperty("plantaludum.analytics.key").orNull.orEmpty()

// Makes the SDK log what it queues and sends, to check on a device what leaves it.
val analyticsDebug = providers.gradleProperty("plantaludum.analytics.debug").orNull.toBoolean()

buildkonfig {
    packageName = "org.plantaludum.mobileapp.config"

    // Base values (fallback when no flavor is set). Must declare every field.
    defaultConfigs {
        buildConfigField(STRING, "KEYCLOAK_BASE_URL", "http://localhost:8095")
        buildConfigField(STRING, "KEYCLOAK_REALM", "plantaludum")
        buildConfigField(STRING, "KEYCLOAK_CLIENT_ID", "plantaludum-mobile")
        buildConfigField(STRING, "API_BASE_URL", "http://localhost:8081")
        buildConfigField(STRING, "ANALYTICS_KEY", analyticsKey)
        buildConfigField(STRING, "ANALYTICS_HOST", "https://eu.i.posthog.com")
        buildConfigField(BOOLEAN, "ANALYTICS_DEBUG", analyticsDebug.toString())
        // Sent with every usage event and every feedback, so that what comes from the development
        // builds can be set apart.
        buildConfigField(STRING, "ENVIRONMENT", "dev")
    }

    defaultConfigs("dev") {
        buildConfigField(STRING, "KEYCLOAK_BASE_URL", "http://localhost:8095")
        buildConfigField(STRING, "API_BASE_URL", devApiBaseUrlOverride ?: "http://localhost:8081")
    }

    defaultConfigs("prod") {
        buildConfigField(STRING, "KEYCLOAK_BASE_URL", "https://auth.plantaludum.org")
        buildConfigField(STRING, "API_BASE_URL", "https://api.plantaludum.org")
        buildConfigField(STRING, "ENVIRONMENT", "prod")
    }

    // Android emulator reaches the host machine at 10.0.2.2 (Keycloak stays on
    // localhost via `adb reverse`; only the direct API call needs the override).
    targetConfigs("dev") {
        create("android") {
            buildConfigField(STRING, "API_BASE_URL", devApiBaseUrlOverride ?: "http://10.0.2.2:8081")
        }
    }
}
