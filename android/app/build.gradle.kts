import java.util.Properties

plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val local = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val mode = providers.gradleProperty("calma.mode").orNull ?: local.getProperty("calma.mode", "dev")
require(mode in setOf("dev", "test", "demo")) { "Unknown Calma environment" }
val publishable = if (mode == "demo") "" else local.getProperty("calma.$mode.publishableKey", "")
require(publishable.isEmpty() || publishable.matches(Regex("sb_publishable_[A-Za-z0-9_-]{12,200}"))) {
    "Only a project publishable key is allowed"
}

android {
    namespace = "com.fantasticefive.calma"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.fantasticefive.calma"
        // Reserve .test for the demo instrumentation APK.
        if (mode != "demo") applicationIdSuffix = if (mode == "test") ".qa" else ".dev"
        buildConfigField("String", "CALMA_MODE", "\"$mode\"")
        buildConfigField("String", "CALMA_PUBLIC", "\"$publishable\"")
        minSdk = 26
        targetSdk = 37
        // Select the suite before JUnit launches an Activity or evaluates assumptions.
        val suite = when (mode) {
            "demo" -> "DemoSuite"
            "test" -> "TestProjectSuite"
            "dev" -> "DevOperatorSuite"
            else -> error("Unsupported instrumentation mode")
        }
        testInstrumentationRunnerArguments["annotation"] = "com.fantasticefive.calma.$suite"
        testInstrumentationRunner = if (mode == "demo") {
            "com.fantasticefive.calma.DemoRunner"
        } else {
            "androidx.test.runner.AndroidJUnitRunner"
        }
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.serialization)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.core)
    debugImplementation(libs.compose.preview)
    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.test.manifest)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.compose.test)
    androidTestImplementation(libs.android.test.runner)
    androidTestImplementation(libs.android.test.junit)
}
