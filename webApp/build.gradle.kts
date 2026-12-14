/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.gradle.language.jvm.tasks.ProcessResources
import org.apache.tools.ant.filters.ReplaceTokens

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    js {
        useEsModules()
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        webMain.dependencies {
            implementation(npm("@js-joda/timezone", "2.23.0"))
        }
        jsMain.dependencies { implementation(libs.maplibre.compose) }
        commonMain.dependencies {
            implementation(project(":shared"))

            implementation(libs.compose.ui)
        }
    }
}

tasks.withType<ProcessResources>().configureEach {
    val endpoint = providers.gradleProperty("generationEndpoint").orElse("").get().trim()
    val htmlAttribute = endpoint.replace("&", "&amp;").replace("\"", "&quot;")
        .replace("<", "&lt;").replace(">", "&gt;")
    val tokens = mapOf("generationEndpoint" to htmlAttribute)
    inputs.property("generationEndpoint", endpoint)
    filesMatching("index.html") {
        filter<ReplaceTokens>("tokens" to tokens)
    }
}
