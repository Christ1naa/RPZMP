plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val collectCoverage = providers.gradleProperty("pw06Coverage").map { it.toBoolean() }.orElse(false)
val releaseSigning = listOf("PW06_KEYSTORE", "PW06_STORE_PASSWORD", "PW06_KEY_ALIAS", "PW06_KEY_PASSWORD")
    .associateWith { providers.environmentVariable(it).orNull }
val signingAvailable = releaseSigning.values.all { !it.isNullOrBlank() }
require(signingAvailable || releaseSigning.values.all { it.isNullOrBlank() }) {
    "Set all four PW06 signing environment variables or leave them unset."
}

android {
    namespace = "ua.kpi.energyforecast.pw06"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "ua.kpi.energyforecast.pw06"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { compose = true; buildConfig = false }
    flavorDimensions += "edition"
    productFlavors {
        create("standard") {
            dimension = "edition"
            manifestPlaceholders["displayName"] = "EnergyForecast PW06"
        }
        create("demo") {
            dimension = "edition"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            manifestPlaceholders["displayName"] = "EnergyForecast Demo"
        }
    }
    signingConfigs {
        if (signingAvailable) create("pw06Release") {
            storeFile = file(releaseSigning.getValue("PW06_KEYSTORE")!!)
            storePassword = releaseSigning.getValue("PW06_STORE_PASSWORD")
            keyAlias = releaseSigning.getValue("PW06_KEY_ALIAS")
            keyPassword = releaseSigning.getValue("PW06_KEY_PASSWORD")
        }
    }
    buildTypes {
        debug {
            enableUnitTestCoverage = collectCoverage.get()
            enableAndroidTestCoverage = collectCoverage.get()
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (signingAvailable) signingConfig = signingConfigs.getByName("pw06Release")
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
