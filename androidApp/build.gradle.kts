import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(projects.shared)

    // Shared Android code compiles against AppAuth (compileOnly there); the app ships it.
    implementation(libs.openid.appauth)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)

    // kotlinx-datetime runs on `java.time`, which is missing below API 26.
    coreLibraryDesugaring(libs.android.desugarJdkLibs)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

// The four variables that hold the release key. docs/delivery/releases.md names them too.
val releaseSigningVariables = listOf(
    "PLANTALUDUM_RELEASE_KEYSTORE_FILE",
    "PLANTALUDUM_RELEASE_KEYSTORE_PASSWORD",
    "PLANTALUDUM_RELEASE_KEY_ALIAS",
    "PLANTALUDUM_RELEASE_KEY_PASSWORD",
)
// GitHub gives an empty text for a secret that the run cannot read, so an empty value counts as absent.
val releaseSigning = releaseSigningVariables.associateWith { name ->
    providers.environmentVariable(name).orNull?.takeIf { it.isNotEmpty() }
}
val missingReleaseSigning = releaseSigning.filterValues { it == null }.keys
// A partial set is a mistake of the caller. Signing with the debug key instead would hide it.
if (missingReleaseSigning.isNotEmpty() && missingReleaseSigning.size < releaseSigningVariables.size) {
    throw GradleException(
        "The release key is incomplete: ${missingReleaseSigning.joinToString()} " +
            "${if (missingReleaseSigning.size == 1) "is" else "are"} missing. " +
            "Set the four variables to sign with the release key, or none to sign with the debug key.",
    )
}

android {
    namespace = "org.plantaludum.mobileapp"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.plantaludum.mobileapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // A publication passes both. The defaults mark a build made outside one.
        versionCode = providers.gradleProperty("plantaludum.version.code").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("plantaludum.version.name").orNull ?: "0.0.0-dev"
        manifestPlaceholders["appAuthRedirectScheme"] = "org.plantaludum.mobileapp"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (missingReleaseSigning.isEmpty()) {
            create("release") {
                storeFile = file(releaseSigning.getValue("PLANTALUDUM_RELEASE_KEYSTORE_FILE")!!)
                storePassword = releaseSigning.getValue("PLANTALUDUM_RELEASE_KEYSTORE_PASSWORD")
                keyAlias = releaseSigning.getValue("PLANTALUDUM_RELEASE_KEY_ALIAS")
                keyPassword = releaseSigning.getValue("PLANTALUDUM_RELEASE_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Without the release key, the debug key keeps the shrunk build installable on a device.
            // The publication verifies the certificate, so such a build cannot be published.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}