plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release builds pass -PreleaseVersion=1.2.3 (from the git tag).
val releaseVersion = providers.gradleProperty("releaseVersion").getOrElse("0.0.1")
val (major, minor, patch) = releaseVersion.split(".").map(String::toInt)

// Signing details only ever come from the environment.
val releaseKeystore = providers.environmentVariable("SIGNING_KEYSTORE")
val releasePassword = providers.environmentVariable("SIGNING_PASSWORD")

android {
    namespace = "io.github.adamnfish.startwatch"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.adamnfish.startwatch"
        minSdk = 33
        targetSdk = 37
        versionCode = major * 10_000 + minor * 100 + patch
        versionName = releaseVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKeystore.isPresent) {
            create("release") {
                storeFile = file(releaseKeystore.get())
                storePassword = releasePassword.get()
                keyAlias = "startwatch"
                keyPassword = releasePassword.get()
            }
        }
    }

    buildTypes {
        debug {
            // Lets a development build sit alongside the released app.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures { compose = true }
    lint {
        warningsAsErrors = false
        abortOnError = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)

    testImplementation(libs.junit)
    testImplementation(libs.json)

    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.junit)
    androidTestImplementation(libs.uiautomator)
}
