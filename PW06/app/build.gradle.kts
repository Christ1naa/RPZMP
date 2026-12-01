import org.gradle.testing.jacoco.tasks.JacocoReport
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension

plugins {
    id("jacoco")
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

jacoco { toolVersion = "0.8.14" }

// Analyze the original standardDebug project bytecode exactly once. Union probe data,
// never add XML counters from different runs. No production package is excluded.
val originalStandardClasses = layout.buildDirectory.dir(
    "intermediates/built_in_kotlinc/standardDebug/compileStandardDebugKotlin/classes")
val standardJvmData = layout.buildDirectory.file(
    "outputs/unit_test_code_coverage/standardDebugUnitTest/testStandardDebugUnitTest.exec")
val androidDataDirectory = providers.gradleProperty("pw06AndroidCoverageDir")
    .orElse(layout.buildDirectory.dir("stage3/android-data").map { it.asFile.absolutePath })
listOf("Jvm", "Android", "Combined").forEach { scope ->
    tasks.register<JacocoReport>("stage3${scope}CoverageReport") {
        group = "verification"
        description = "$scope coverage over all original standardDebug production Kotlin classes."
        dependsOn("compileStandardDebugKotlin")
        classDirectories.setFrom(fileTree(originalStandardClasses) { include("**/*.class") })
        sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))
        if (scope != "Android") {
            dependsOn("testStandardDebugUnitTest")
            executionData(standardJvmData)
        }
        if (scope != "Jvm") executionData(fileTree(androidDataDirectory) { include("**/*.ec") })
        reports {
            xml.required.set(true)
            html.required.set(true)
            xml.outputLocation.set(layout.buildDirectory.file("reports/coverage/stage3/$scope/report.xml"))
            html.outputLocation.set(layout.buildDirectory.dir("reports/coverage/stage3/$scope/html"))
        }
        doFirst {
            require(executionData.files.any { it.isFile && it.length() > 0 }) { "No current execution data for $scope." }
        }
    }
}

val collectCoverage = providers.gradleProperty("pw06Coverage").map { it.toBoolean() }.orElse(false)
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> { isEnabled = collectCoverage.get() }
}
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
    implementation("androidx.exifinterface:exifinterface:1.4.2")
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
    // Espresso 3.7 fixes removed reflective InputManager APIs on modern Android.
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.4.1")
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
