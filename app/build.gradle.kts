plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Discord's SDK files are extracted into ./sdk by the build workflow (never committed: Discord does not allow
// redistributing the SDK). Without them the app still builds and runs in test mode.
val sdkDir = rootProject.file("sdk")
val hasSdk = sdkDir.resolve("include/discordpp.h").exists() &&
    sdkDir.resolve("jniLibs/arm64-v8a/libdiscord_partner_sdk.so").exists()
// The Application ID comes from the environment (a GitHub secret) so it is never written into the repository.
val discordAppId = (System.getenv("DISCORD_APP_ID")?.takeIf { it.isNotBlank() } ?: (project.findProperty("discordAppId") as String?) ?: "")
    .trim().ifEmpty { "0" }
val keystorePath: String? = System.getenv("KEYSTORE_PATH")

android {
    namespace = "dev.pvppresence.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.pvppresence.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "1.0.0"

        buildConfigField("String", "DISCORD_APP_ID", "\"$discordAppId\"")
        manifestPlaceholders["discordScheme"] = "discord-$discordAppId"

        if (hasSdk) {
            ndk { abiFilters.add("arm64-v8a") }
            externalNativeBuild { cmake { arguments += "-DSDK_DIR=${sdkDir.absolutePath}" } }
        }
    }

    buildFeatures { buildConfig = true }

    // Release signing with a fixed key, so every update can be installed over the previous version.
    signingConfigs {
        if (keystorePath != null && file(keystorePath).exists()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    if (hasSdk) {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
        sourceSets.getByName("main").jniLibs.srcDir(sdkDir.resolve("jniLibs"))
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.core:core:1.13.1")
    if (hasSdk) {
        implementation(fileTree(sdkDir.resolve("libs")) { include("*.jar") })
    }
}
