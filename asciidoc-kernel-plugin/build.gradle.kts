import build.workspace.WorkspaceCatalogCoordinates

plugins {
    // CNV-27 — ergonomic borough facade for contract library boroughs (N0/N1):
    // applies `library`, `quality`, `lint` and `kover` from the conventions
    // source tree (see `settings.gradle.kts` source substitution).
    id("education.cccp.build.borough.library")
    // Publishing stays explicit: the facade library role does not include it.
    id("education.cccp.build.publishing")
    // CNV-HYG-3 — engineering hygiene convention resolved from the conventions
    // source tree (see `settings.gradle.kts` source substitution).
    id("education.cccp.build.hygiene")
}

// CNV-HYG-3 — `asciidoc-kernel-plugin/` is the Gradle build directory while the
// git repository root holds `.github/` and `CHANGELOG.md`.
hygieneConventions {
    actionsPinned {
        enabled = true
        rootDir = rootProject.projectDir.parentFile
    }
    changelog {
        enabled = true
        file = "../CHANGELOG.md"
    }
    evals {
        enabled = true
    }
}

group = "education.cccp"
// EPIC BOM-PROPAGATION — the artefact version is derived from the published
// workspace catalogue (single source), with an explicit `-Pversion` override
// for tag-driven releases. No literal fallback that can drift from the BOM.
val derivedVersion: String =
    ws.versions.asciidoc.kernel
        .get()
version = providers.gradleProperty("version").getOrElse(derivedVersion)

kotlin.jvmToolchain(25)

// EPIC BOM-PROPAGATION — the BOM platform version is derived from the same
// catalogue (`[versions].workspace-bom`), never a duplicated literal.
// PINS-BOM-5 — channel-aware workspace-bom platform derived from the `ws` catalogue.
val workspaceBomPlatform: String =
    WorkspaceCatalogCoordinates.workspaceBomNotation(
        providers.gradleProperty("channel").getOrElse("central"),
        ws.versions.workspace.bom
            .get(),
    )

dependencies {
    // MEM-AK-2 — the N1 POM imports the workspace BOM (single version source).
    api(platform(workspaceBomPlatform))
    // Engine adapters are implementation details; the public API is the neutral model.
    implementation(libs.asciidoctorj)
    implementation(libs.asciidoc.parser)
    implementation(libs.asciidoc.html.renderer)

    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertj)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

publishingConventions {
    publicationType = "LIBRARY"
    website = "https://github.com/cccp-education/asciidoc-kernel-gradle"
    vcsUrl = "https://github.com/cccp-education/asciidoc-kernel-gradle.git"
    pomName = "AsciiDocKernel"
    pomDescription =
        "N1 engine-neutral AsciiDoc reader kernel: document model, metadata, " +
        "source locations, engine port/resolver, AsciidoctorJ and asciidoc-kmp adapters."
}

java {
    withJavadocJar()
    withSourcesJar()
}

tasks.named<Jar>("sourcesJar") {
    // The vendored Reveal.js runtime and converter are binary resources, not sources.
    exclude("asciidoc/kernel/revealjs/runtime/**", "asciidoc/kernel/revealjs/converter/**")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
    repositories {
        mavenCentral()
    }
}
