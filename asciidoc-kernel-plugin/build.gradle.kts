plugins {
    `java-library`
    `maven-publish`
    alias(libs.plugins.kotlin.jvm)
    id("education.cccp.build.publishing") version "0.0.28"
    id("education.cccp.build.lint") version "0.0.28"
}

group = "education.cccp"
version = providers.gradleProperty("version").getOrElse("0.1.0")

kotlin.jvmToolchain(25)

dependencies {
    // Engine adapters are implementation details; the public API is the neutral model.
    implementation(libs.asciidoctorj)
    implementation(libs.asciidoc.parser)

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
