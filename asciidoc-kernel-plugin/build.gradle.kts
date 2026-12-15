plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.kotlin.jvm)
    id("education.cccp.build.publishing") version "0.0.31"
    id("education.cccp.build.lint") version "0.0.31"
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
val workspaceBomVersion: String =
    ws.versions.workspace.bom
        .get()

dependencies {
    // MEM-AK-2 — the N1 POM imports the workspace BOM (single version source).
    api(platform("education.cccp:workspace-bom:$workspaceBomVersion"))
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
