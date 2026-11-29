import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    id("com.google.gms.google-services")
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-analytics")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.3")
    runtimeOnly(libs.maplibre.runtime)
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    debugImplementation(libs.kotlinx.coroutinesCore)
}

// Keep machine-specific server configuration beside sdk.dir for Android Studio Run.
val localConfiguration = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
val configuredGenerationEndpoint = providers.gradleProperty("generationEndpoint").orNull
    ?: localConfiguration.getProperty("generationEndpoint")
val configuredGenerationRequiresAuth = (providers.gradleProperty("generationRequiresAuth").orNull
    ?: localConfiguration.getProperty("generationRequiresAuth"))?.toBooleanStrict()

android {
    namespace = "com.example.rnd_transit_mtl"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.example.rnd_transit_mtl"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 2
        versionName = "1.1-beta"
        manifestPlaceholders["generationEndpoint"] = configuredGenerationEndpoint.orEmpty()
        manifestPlaceholders["generationRequiresAuth"] = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        debug {
            manifestPlaceholders["generationEndpoint"] = (configuredGenerationEndpoint ?: "http://10.0.2.2:18088/v1/trips/generate")
            manifestPlaceholders["generationRequiresAuth"] = configuredGenerationRequiresAuth
                ?: (configuredGenerationEndpoint != null)
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}
