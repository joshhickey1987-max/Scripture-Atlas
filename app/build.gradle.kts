plugins {
    id("com.android.application") version "9.4.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
}
android {
    namespace = "com.scriptureatlas.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.scriptureatlas.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.0-rc1"
        testInstrumentationRunner = "com.scriptureatlas.app.AtlasSmoke"
    }
    buildFeatures { compose = true }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}
dependencies {
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3:1.3.2")
    implementation("com.google.mlkit:genai-prompt:1.0.0")
    implementation("com.google.mlkit:genai-text-to-speech:1.0.0-alpha2")
    testImplementation("junit:junit:4.13.2")
}
