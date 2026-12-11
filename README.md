# AsciiDoc Kernel (N1)

Engine-neutral AsciiDoc **reader** contract — the `video-kernel` pattern applied
to AsciiDoc: a neutral document model plus an `AsciiDocEngine` port, a resolver,
and two adapters.

Coordinates: `education.cccp:asciidoc-kernel:0.1.0` (Apache 2.0, Maven Central).

## Repository layout — article 0124

This repository follows the workspace `*-gradle` layout: a thin **container
root** and an **independent plugin/library build** in `asciidoc-kernel-plugin/`.

```text
asciidoc-kernel-gradle/            ← repository root (container, no business logic)
├── build.gradle.kts               ← root build (comment only)
├── settings.gradle.kts            ← rootProject.name = "asciidoc-kernel-gradle"
├── gradlew + gradle/wrapper/      ← root wrapper (CI/verification)
├── ci/run.sh                      ← CI contract → cd asciidoc-kernel-plugin
├── .github/workflows/test.yml
├── README.md
└── asciidoc-kernel-plugin/        ← INDEPENDENT BUILD (own wrapper/settings/catalog)
    ├── gradlew + gradle/
    ├── settings.gradle.kts        ← rootProject.name = "asciidoc-kernel"
    ├── build.gradle.kts           ← java-library + publishing
    ├── src/main/kotlin/asciidoc/kernel/…
    ├── src/test/kotlin/…
    ├── .agents/                   ← governance
    └── AGENT.adoc / BACKLOG.adoc
```

The N1 library is built and published from `asciidoc-kernel-plugin/` — never
from the root. The root is the consumer-facing entry point and the CI contract.

## Build

```bash
# CI (root container) — runs the independent build
./ci/run.sh test

# The library itself
cd asciidoc-kernel-plugin
./gradlew build
./gradlew publishToMavenLocal      # for a consumer root
```

## Pipeline

```text
AsciiDocSource ──▶ AsciiDocEngine ──▶ AsciiDocResult
                     ▲
        ┌────────────┴────────────┐
 AsciidoctorJEngine         AsciidocKmpEngine
 (reference)                (ASG, asciidoc-kmp 0.2.0)
```

## Public API

Only `asciidoc.kernel.*` types are contractual:

- `AsciiDocDocument`, `AsciiDocSection`, `AsciiDocParagraph`, `AsciiDocListing`,
  `AsciiDocTable`, `AsciiDocList`, `AsciiDocAdmonition`, `AsciiDocContainer`, …
- `AsciiDocInline` (`InlineText`, `InlineSpan`, `InlineLink`, `InlineRef`,
  `InlineMacro`, `InlineLineBreak`)
- `BlockMetadata` (`style`, `id`, `roles`, `options`, `title`, `named`) and
  `SourceLocation`
- `AsciiDocEngine`, `AsciiDocEngineResolver`, `AsciiDocCapability`

The adapters depend on AsciidoctorJ / asciidoc-kmp as `implementation` details;
those types are never exposed.

## Usage

```kotlin
val resolver = AsciiDocEngineResolver(
    listOf(AsciidoctorJEngine(), AsciidocKmpEngine()),
    defaultId = "asciidoctorj",
)

val engine = resolver.resolve("asciidoc-kmp")
val result = engine.read(
    AsciiDocSource(text = source, path = "deck.adoc", baseDir = deckDir),
    AsciiDocReadOptions(baseDir = deckDir),
)
val document = result.document
```

Capabilities are explicit (`READER`, `INCLUDES`, `SOURCE_LOCATIONS`;
`HTML`/`PDF`/`EPUB` reserved for future renderers). The resolver throws on an
unsupported capability instead of degrading silently.

## Contract

`AsciiDocEngineContractTest` proves both engines expose the same normalized
structure/metadata on a fixture, resolve includes with source locations, and can
read the five real workspace decks. The contract is phase 1: structure, metadata
and locations; inline rendering stays engine-specific.

## Status

- Bootstrap (S-000): US-0→US-4 delivered.
- `0.1.0` published on Maven Central.
- US-5 (hyperframes adoption): `HF-AK-1` delivered — the consumer selects
  `asciidoctorj` (default) or `asciidoc-kmp` behind its own `AsciiDocReader` port.
- Since `asciidoc-kmp 0.2.0` the adapter reads through the parser's line-based
  preprocessor (`ParseOptions`): `include::` with `leveloffset`, tags, `lines`
  and `indent`, and `ifdef`/`ifndef`/`ifeval` are handled as in Asciidoctor (US-8).
