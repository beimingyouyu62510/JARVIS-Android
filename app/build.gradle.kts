plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val debugStorePath = System.getenv("JARVIS_DEBUG_KEYSTORE_PATH")
val debugStorePassword = System.getenv("JARVIS_DEBUG_STORE_PASSWORD")
val debugKeyAlias = System.getenv("JARVIS_DEBUG_KEY_ALIAS")
val debugKeyPassword = System.getenv("JARVIS_DEBUG_KEY_PASSWORD")
val hasStableDebugSigning = listOf(debugStorePath, debugStorePassword, debugKeyAlias, debugKeyPassword).all { !it.isNullOrBlank() }

val releaseStorePath = System.getenv("JARVIS_RELEASE_KEYSTORE_PATH")
val releaseStorePassword = System.getenv("JARVIS_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("JARVIS_RELEASE_KEY_ALIAS")
val releaseKeyPassword = System.getenv("JARVIS_RELEASE_KEY_PASSWORD")
val hasStableReleaseSigning = listOf(releaseStorePath, releaseStorePassword, releaseKeyAlias, releaseKeyPassword).all { !it.isNullOrBlank() }

android {
    namespace = "dev.jarvis.android"
    compileSdk = 35

    signingConfigs {
        if (hasStableDebugSigning) {
            create("stableDebug") {
                storeFile = file(debugStorePath!!)
                storePassword = debugStorePassword
                keyAlias = debugKeyAlias
                keyPassword = debugKeyPassword
            }
        }
        if (hasStableReleaseSigning) {
            create("stableRelease") {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "dev.jarvis.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "0.5.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildTypes {
        getByName("debug") {
            if (hasStableDebugSigning) {
                signingConfig = signingConfigs.getByName("stableDebug")
            }
        }
        getByName("release") {
            if (hasStableReleaseSigning) {
                signingConfig = signingConfigs.getByName("stableRelease")
            }
        }
    }
}

tasks.configureEach {
    if (name == "assembleRelease" || name == "bundleRelease") {
        doFirst {
            check(hasStableReleaseSigning) {
                "Release builds require the dedicated JARVIS_RELEASE_* signing environment. Never distribute an unsigned or debug-signed release."
            }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
