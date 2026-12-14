# AsciiDoc Kernel (N1)

Engine-neutral AsciiDoc **reader** contract — the `video-kernel` pattern applied
to AsciiDoc: a neutral document model plus an `AsciiDocEngine` port, a resolver,
and two adapters (`AsciidoctorJEngine` reference, `AsciidocKmpEngine` opt-in).

Coordinates: `education.cccp:asciidoc-kernel:0.1.4` (Apache 2.0, Maven Central).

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
 (reference)                (ASG, asciidoc-kmp 0.3.0)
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

## Text contract — author text

The neutral model exposes **author text**: the characters the author wrote in the
source, before any typographic/quote substitution, without attribute resolution.

- `AsciidoctorJEngine` applies Asciidoctor's `quotes`/`replacements`
  substitutions, then decodes the resulting entities back to source-like text.
- `AsciidocKmpEngine` reads the parser's own source map
  (`ParseResult.sourceText(location)`) at each text node.

Both engines therefore project the **same** text for a title or a paragraph, and
literal characters (curly quotes `“”`, `d'application`) are preserved as
written. Attribute references (`{attr}`) are not resolved — that is the
renderer's job.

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

## Preprocessor and includes

`asciidoc-kmp 0.2.0` ships the line-based preprocessor. The adapter reads through
`ParseOptions`, so `include::` (with `leveloffset`, `tag`/`tags`, `lines`,
`indent`, `opts=optional`) and `ifdef`/`ifndef`/`ifeval` are handled as in
Asciidoctor. Nested includes resolve from the including file, and locations name
the real source file and line; preprocessor problems surface as diagnostics.

## Contract

`AsciiDocEngineContractTest` proves both engines expose the same normalized
structure/metadata on a fixture, resolve `include::` with source locations, and
can read the five real workspace decks. `AsciidocKmpTextProjectionTest` and
`AsciidocKmpPreprocessorTest` pin the asciidoc-kmp side (author text, includes,
`leveloffset`/tags, conditionals). Inline rendering stays engine-specific.

## Releases

- `0.1.0` — neutral model, ports/resolver, both adapters, contract suite.
- `0.1.1` — POM imports the workspace BOM; titles normalized.
- `0.1.2` — author-text projection via `ParseResult.sourceText`;
  `asciidoc-kmp 0.2.0` preprocessor (`ParseOptions`).
- `0.1.3` — Reveal.js runtime/converter bundled.
- `0.1.4` — engine-neutral Reveal.js adapter over `html-renderer`.
- Working tree — engines on `asciidoc-kmp 0.3.0`: the new `InlineReplacement`
  node is projected to its author `source`, so author text is preserved.

## Status

- US-0→US-5, US-7 and US-8 delivered. `0.1.4` is on Maven Central and catalogued
  in the workspace BOM/catalog (`workspace-bom`/`workspace-catalog 0.0.176+`).
- Consumer: `hyperframes 0.0.22` reads through this kernel (`asciidoctorj`
  default, `asciidoc-kmp` opt-in) and compares paragraph text across both engines
  (`RealDeckReadParityTest`).
- Remaining: US-6 — `document` adoption (diagnostics/structure, renderer
  unchanged).
