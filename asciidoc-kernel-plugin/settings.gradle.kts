@file:Suppress("UnstableApiUsage")

pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        mavenCentral()
    }
}

// GBL-014 — the publication channel is a build property, never a branch.
val publicationChannel = providers.gradleProperty("channel").getOrElse("central")

if (publicationChannel == "jitpack") {
    pluginManagement.repositories.maven("https://jitpack.io")
    pluginManagement.resolutionStrategy.eachPlugin {
        if (requested.id.id.startsWith("education.cccp.build.")) {
            useModule("com.github.cccp-education.conventions-gradle:conventions-plugin:0.0.28")
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention").version("1.0.0")
    id("com.gradleup.nmcp.settings").version("1.5.0")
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

// EPIC BOM-PROPAGATION — single source of truth of the consumer build.
// The catalogue version lives in `gradle.properties` (`workspaceCatalogVersion`):
// it is the ONE pin a borough bumps on a BOM release. The BOM platform and the
// artefact version are derived from this catalogue in `build.gradle.kts`.
val workspaceCatalogVersion: String =
    providers.gradleProperty("workspaceCatalogVersion").orNull?.takeIf { it.isNotBlank() }
        ?: error("workspaceCatalogVersion is missing from gradle.properties")

dependencyResolutionManagement {
    repositories {
        mavenLocal()
        mavenCentral()
    }
    versionCatalogs {
        create("ws") {
            if (publicationChannel == "central") {
                from("education.cccp:workspace-catalog:${workspaceCatalogVersion.removePrefix("v")}")
            } else {
                // Legacy JitPack channel (deactivated by default since 2026-11-30):
                // its tags stop at the last JitPack release, keep that pin.
                from("com.github.cccp-education.workspace-bom:workspace-catalog:0.0.136")
            }
        }
    }
}

rootProject.name = "asciidoc-kernel"

if (publicationChannel == "jitpack") {
    dependencyResolutionManagement.repositories.maven("https://jitpack.io")
}
