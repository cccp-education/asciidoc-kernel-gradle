@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention").version("1.0.0")
    // CNV-21-5 / CNV-25 — channel, repositories, workspace catalogue `ws`,
    // JitPack shim and Central Portal (nmcp) settings are supplied by the shared
    // settings plugin (data below).
    id("education.cccp.build.workspace") version "0.0.61"
}

// EPIC BOM-PROPAGATION / MEM-CAT-3 — single data source in `gradle.properties`
// (`workspaceCatalogVersion`). The channel projection lives in the settings plugin.
val workspaceCatalogVersion: String =
    providers.gradleProperty("workspaceCatalogVersion").orNull?.takeIf { it.isNotBlank() }
        ?: error("workspaceCatalogVersion is missing from gradle.properties")

workspaceConventions {
    catalogVersion = workspaceCatalogVersion.removePrefix("v")
    jitpackCatalogVersion = "0.0.136"
    jitpackConventionsVersion = "0.0.19"
    projectName = "asciidoc-kernel"
}
