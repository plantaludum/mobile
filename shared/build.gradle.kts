import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)

    alias(libs.plugins.jetbrains.kotlin.serialization)

    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)

    alias(libs.plugins.kotlinCocoapods)

    alias(libs.plugins.buildkonfig)
}

kotlin {
    // The iOS framework is produced and integrated through the CocoaPods plugin
    // (see the `cocoapods {}` block) — not via embedAndSign — because the shared
    // module has a CocoaPods dependency (AppAuth).
    iosArm64()
    iosSimulatorArm64()
    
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
        commonMain.dependencies {
            implementation(libs.compose.runtime)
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

            implementation(libs.plantaludum.gbif.sdk)
            implementation(libs.plantaludum.api.sdk)

            implementation(libs.kermit)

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

    cocoapods {
        // Required properties
        // Specify the required Pod version here
        // Otherwise, the Gradle project version is used
        version = "1.0"
        summary = "Plantaludum shared KMP module"
        homepage = "https://plantaludum.org"

        ios.deploymentTarget = "15.0"

        // Lets Gradle sync run `pod install` for the iOS app automatically.
        podfile = project.file("../iosApp/Podfile")

        pod("AppAuth") {
            version = "~> 3.0.0"
        }

        // Optional properties
        // Configure the Pod name here instead of changing the Gradle project name
        // name = "MyCocoaPod"

        framework {
            // Module name imported from Swift (`import Shared`).
            baseName = "Shared"

            // Static: the app links AppAuth (provided by CocoaPods) at its final
            // link step, instead of the Kotlin framework having to link it itself.
            isStatic = true
            // Dependency export
            // Uncomment and specify another project module if you have one:
            // export(project(":<your other KMP module>"))
            transitiveExport = false // This is default.
            linkerOpts.add("-lsqlite3")
        }

        // Maps custom Xcode configuration to NativeBuildType
        xcodeConfigurationToNativeBuildType["CUSTOM_DEBUG"] = NativeBuildType.DEBUG
        xcodeConfigurationToNativeBuildType["CUSTOM_RELEASE"] = NativeBuildType.RELEASE
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)

    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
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

buildkonfig {
    packageName = "org.plantaludum.mobileapp.config"

    // Base values (fallback when no flavor is set). Must declare every field.
    defaultConfigs {
        buildConfigField(STRING, "KEYCLOAK_BASE_URL", "http://localhost:8095")
        buildConfigField(STRING, "KEYCLOAK_REALM", "plantaludum")
        buildConfigField(STRING, "KEYCLOAK_CLIENT_ID", "plantaludum-mobile")
        buildConfigField(STRING, "API_BASE_URL", "http://localhost:8081")
    }

    defaultConfigs("dev") {
        buildConfigField(STRING, "KEYCLOAK_BASE_URL", "http://localhost:8095")
        buildConfigField(STRING, "API_BASE_URL", devApiBaseUrlOverride ?: "http://localhost:8081")
    }

    defaultConfigs("prod") {
        buildConfigField(STRING, "KEYCLOAK_BASE_URL", "https://auth.plantaludum.org")
        buildConfigField(STRING, "API_BASE_URL", "https://api.plantaludum.org")
    }

    // Android emulator reaches the host machine at 10.0.2.2 (Keycloak stays on
    // localhost via `adb reverse`; only the direct API call needs the override).
    targetConfigs("dev") {
        create("android") {
            buildConfigField(STRING, "API_BASE_URL", devApiBaseUrlOverride ?: "http://10.0.2.2:8081")
        }
    }
}

tasks.matching { it.name.startsWith("podGen") }.configureEach {
    doLast {
        val podfile = layout.buildDirectory
            .file("cocoapods/synthetic/ios/Podfile")
            .get()
            .asFile

        if (podfile.exists()) {
            val content = podfile.readText()
            if (!content.contains("post_install")) {
                podfile.appendText(
                    """

                    post_install do |installer|
                      installer.pods_project.targets.each do |target|
                        target.build_configurations.each do |config|
                          config.build_settings['IPHONEOS_DEPLOYMENT_TARGET'] = '15.0'
                        end
                      end
                    end
                    """.trimIndent()
                )
            }
        }
    }
}
