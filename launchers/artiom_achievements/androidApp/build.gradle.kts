/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.achievementtracker"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.example.achievementtracker"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures.compose = true
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.13.0")
}
