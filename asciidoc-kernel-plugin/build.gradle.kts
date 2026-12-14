plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.kotlin.jvm)
    id("education.cccp.build.publishing") version "0.0.31"
    id("education.cccp.build.lint") version "0.0.31"
}

group = "education.cccp"
version = providers.gradleProperty("version").getOrElse("0.1.3")

kotlin.jvmToolchain(25)

dependencies {
    // MEM-AK-2 — the N1 POM imports the workspace BOM (single version source).
    api(platform("education.cccp:workspace-bom:0.0.178"))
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
