/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

rootProject.name = "RND_Transit_MTL"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral {
            if (System.getenv("USE_MAVEN_CENTRAL_MIRROR") == "true") {
                url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            }
        }
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral {
            if (System.getenv("USE_MAVEN_CENTRAL_MIRROR") == "true") {
                url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":desktopApp")
include(":shared")
include(":webApp")
include(":backend")
include(":backend:launcher")
