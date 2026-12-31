# Changelog

All notable changes to `asciidoc-kernel-gradle` are documented in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed

- Re-pinned workspace catalogue to 0.0.281 and conventions workspace plugin to 0.0.62; locks refreshed.
- Durable activation of `verifyNoGuardDuplication` guard.
- Adopted the `education.cccp.build.borough.library` convention facade (CNV-27),
  replacing the manual `java-library`/`maven-publish`/`org.jetbrains.kotlin.jvm`
  plugins and the standalone `lint`/`quality` conventions; `publishing` and
  `hygiene` remain explicit.
- Refreshed the dependency locks (`dependencies --write-locks`): the `library`
  convention adds the test dependencies (JUnit 5.12.2) and all configurations
  resolve the `workspace-bom` platform `0.0.279`.
- Aligned the workspace catalogue pin on `0.0.279`, derived the BOM platform
  from the channel-aware `WorkspaceCatalogCoordinates.workspaceBomNotation`
  helper, and durably activated `verifyWorkspaceBomPin` and
  `verifyCentralPortalCentralized` in `gradle.properties`.

### Added

- Adoption of the `education.cccp.build.hygiene` convention (CNV-HYG-3 rollout)
  via conditional `includeBuild` source substitution, `CHANGELOG.md` validation
  and SHA-pinned GitHub Actions.
- Composite action `.github/actions/checkout-conventions-source`.

### Validation

- Local gates: `compileKotlin compileTestKotlin ktlintCheck validatePlugins --offline`
  and `verifyActionsPinned verifyChangelogEntry verifyEvals --offline` green.
- CI proof: manual `test.yml` run documented in the session report.
