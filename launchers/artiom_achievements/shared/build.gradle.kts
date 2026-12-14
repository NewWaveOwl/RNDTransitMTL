/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    android {
        namespace = "com.example.achievementtracker.shared"
        compileSdk = 37
        minSdk = 24
        withHostTest { }
        androidResources.enable = true
    }
    js {
        browser()
    }
    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
        commonMain.get().kotlin.srcDir("src/statistics/kotlin")
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.compose.material3:material3:1.12.0-alpha03")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.13.0")
        }
        jsMain.dependencies {
            implementation("org.jetbrains.kotlin:kotlin-dom-api-compat:2.4.20")
        }
    }
}

compose.resources {
    packageOfResClass = "com.example.achievementtracker.resources"
}
