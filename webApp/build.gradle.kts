/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.gradle.language.jvm.tasks.ProcessResources
import java.net.URI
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
    val journalOrigin = providers.gradleProperty("travelJournalOrigin").orElse("").get().trim()
    if (journalOrigin.isNotEmpty()) {
        val origin = URI(journalOrigin)
        val httpsOrigin = Regex("""https://[A-Za-z0-9.-]+(:[0-9]{1,5})?/?""")
        require(httpsOrigin.matches(journalOrigin) && origin.host != null &&
            (origin.port == -1 || origin.port in 1..65535)) {
            "travelJournalOrigin must be an HTTPS origin, e.g. https://journal.example.org"
        }
    }
    inputs.property("travelJournalOrigin", journalOrigin)
    val tokens = mapOf("generationEndpoint" to htmlAttribute, "travelJournalOrigin" to journalOrigin)
    inputs.property("generationEndpoint", endpoint)
    filesMatching("index.html") {
        filter<ReplaceTokens>("tokens" to tokens)
    }
}
