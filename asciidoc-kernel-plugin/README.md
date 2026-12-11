# AsciiDoc Kernel (N1)

Engine-neutral AsciiDoc **reader** contract — the `video-kernel` pattern applied
to AsciiDoc: a neutral document model plus an `AsciiDocEngine` port, a resolver,
and two adapters.

```text
AsciiDocSource ──▶ AsciiDocEngine ──▶ AsciiDocResult
                     ▲
        ┌────────────┴────────────┐
 AsciidoctorJEngine         AsciidocKmpEngine
 (reference)                (ASG, asciidoc-kmp 0.1.5)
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

- Bootstrap (S-000): US-0→US-4 delivered; tests pass in bootstrap.
- `asciidoc-kmp 0.1.5` does **not** publish the line-based preprocessor yet
  (it is on `develop`); the adapter resolves `include::` by parsing/splicing and
  does not claim `leveloffset`/tags/conditionals yet.
- Publication `education.cccp:asciidoc-kernel:0.1.0` and consumer adoption are
  tracked in `BACKLOG.adoc` (US-5→US-7).
