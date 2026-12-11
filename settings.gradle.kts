// Root container — asciidoc-kernel-gradle (article 0124).
// The Gradle build of the N1 library lives in asciidoc-kernel-plugin/, an
// independent build with its own wrapper, settings and version catalog.
// This root never includes it: it is a consumer-facing container, exactly like
// the other foundry/public/*-gradle repositories.
pluginManagement.repositories.mavenLocal()
pluginManagement.repositories.gradlePluginPortal()

// GBL-014 — the publication channel is a build property, never a branch.
val publicationChannel = providers.gradleProperty("channel").getOrElse("central")

if (publicationChannel == "jitpack") {
    // CNV-16 — JitPack mirror for the education.cccp.build.* conventions
    // (bypasses Sonatype / Gradle Plugin Portal). The JitPack tag is pinned while
    // the canonical plugin declarations may stay on the released version.
    pluginManagement.repositories.maven("https://jitpack.io")
    pluginManagement.resolutionStrategy.eachPlugin {
        if (requested.id.id.startsWith("education.cccp.build.")) {
            useModule("com.github.cccp-education.conventions-gradle:conventions-plugin:0.0.28")
        }
    }
}

rootProject.name = "asciidoc-kernel-gradle"

if (publicationChannel == "jitpack") {
    dependencyResolutionManagement.repositories.maven("https://jitpack.io")
}
