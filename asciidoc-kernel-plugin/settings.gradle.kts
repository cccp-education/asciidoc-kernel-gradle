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
    id("com.gradleup.nmcp.settings").version("1.5.0")
    // CNV-21-5 — channel, repositories, workspace catalogue `ws` and JitPack shim
    // are supplied by the shared settings plugin (data below).
    id("education.cccp.build.workspace") version "0.0.57"
}

val globalProps =
    java.util.Properties().also {
        val globalFile = file(System.getProperty("user.home") + "/.gradle/gradle.properties")
        if (globalFile.exists()) it.load(globalFile.inputStream())
    }

nmcpSettings {
    centralPortal {
        username = globalProps.getProperty("ossrhUsername") ?: ""
        password = globalProps.getProperty("ossrhPassword") ?: ""
        publishingType = "AUTOMATIC"
    }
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
