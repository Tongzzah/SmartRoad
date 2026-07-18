plugins {
    alias(libs.plugins.android.application)
}

import java.util.Properties
import java.io.FileInputStream

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

val rawMapsApiKey = localProperties.getProperty("MAPS_API_KEY") ?: ""
val rawApiBaseUrl = localProperties.getProperty("API_BASE_URL") ?: ""

val formattedMapsApiKey = if (rawMapsApiKey.startsWith("\"") && rawMapsApiKey.endsWith("\"")) rawMapsApiKey else "\"$rawMapsApiKey\""
val formattedApiBaseUrl = if (rawApiBaseUrl.startsWith("\"") && rawApiBaseUrl.endsWith("\"")) rawApiBaseUrl else "\"$rawApiBaseUrl\""
val cleanMapsApiKey = rawMapsApiKey.replace("\"", "")

android {
    namespace = "com.example.smartroad"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.smartroad"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", formattedApiBaseUrl)
        buildConfigField("String", "MAPS_API_KEY", formattedMapsApiKey)
        manifestPlaceholders["MAPS_API_KEY"] = cleanMapsApiKey
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Maps & Location
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    // Image loading
    implementation(libs.glide)
    annotationProcessor(libs.glide.compiler)

    // Security / EncryptedSharedPreferences
    implementation(libs.security.crypto)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}