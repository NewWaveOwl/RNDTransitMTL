/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation("net.java.dev.jna:jna:5.19.1")

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.example.rnd_transit_mtl.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.example.rnd_transit_mtl"
            packageVersion = "1.0.0"
            windows { iconFile.set(project.file("src/main/resources/app_icon.ico")) }
            linux { iconFile.set(project.file("src/main/resources/app_icon.png")) }
            macOS { iconFile.set(project.file("src/main/resources/app_icon.icns")) }
        }
    }
}

tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
    classpath(files("src/debug/resources"))
}
