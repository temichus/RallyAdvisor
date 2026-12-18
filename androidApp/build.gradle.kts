import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

// One version for both platforms, kept in iosApp/Version.xcconfig (KEY = value lines).
val appVersion = rootProject.file("iosApp/Version.xcconfig").readLines()
    .filter { "=" in it && !it.trimStart().startsWith("//") }
    .associate { it.substringBefore("=").trim() to it.substringAfter("=").trim() }

android {
    namespace = "com.kazimirau.rallyadvisor.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kazimirau.rallyadvisor"
        minSdk = 24
        targetSdk = 36
        versionCode = appVersion.getValue("CURRENT_PROJECT_VERSION").toInt()
        versionName = appVersion.getValue("MARKETING_VERSION")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Upload key for Google Play. The keystore stays outside the repository; the path, alias and
    // password come from environment variables (see the build script in dev/bash). Without them
    // the release build is simply left unsigned, so debug builds and tests are unaffected.
    val uploadKeystore = System.getenv("RALLY_KEYSTORE_FILE")
    val uploadPassword = System.getenv("RALLY_KEYSTORE_PASSWORD")
    if (uploadKeystore != null && uploadPassword != null) {
        signingConfigs {
            create("release") {
                storeFile = file(uploadKeystore)
                storePassword = uploadPassword
                keyAlias = System.getenv("RALLY_KEY_ALIAS") ?: "upload"
                keyPassword = uploadPassword
            }
        }
        buildTypes {
            getByName("release") {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-osmand.pro")
        }
        debug {
            // Its own package name, so a debug build installs next to the one from Google Play (signed with another key).
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true   // the OsmAnd interface in src/main/aidl
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.core)
}
