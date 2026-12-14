# AsciiDoc Kernel (N1)

Engine-neutral AsciiDoc **reader** contract — the `video-kernel` pattern applied
to AsciiDoc: a neutral document model plus an `AsciiDocEngine` port, a resolver,
and two adapters.

Coordinates: `education.cccp:asciidoc-kernel:0.1.4` (Apache 2.0, Maven Central).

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
literal characters (curly quotes `“”`, `d'application`) are preserved as written.
Attribute references (`{attr}`) are not resolved — that is the renderer's job.

## Preprocessor and includes

`asciidoc-kmp 0.3.0` ships the line-based preprocessor. The adapter reads through
`ParseOptions`, so `include::` (with `leveloffset`, `tag`/`tags`, `lines`,
`indent`, `opts=optional`) and `ifdef`/`ifndef`/`ifeval` are handled as in
Asciidoctor. Nested includes resolve from the including file, and locations name
the real source file and line; preprocessor problems surface as diagnostics.

From `0.3.0` a typographic replacement (`'`, `--`, `...`, `(C)`, the arrows) is
its own `InlineReplacement(source, value)` node instead of text written into
`InlineText.value`. The adapter projects `source`, so the author-text contract is
unchanged: `--` stays `--`, `d'application` keeps the straight apostrophe.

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
structure/metadata on a fixture, resolve `include::` with source locations, and
can read the five real workspace decks. `AsciidocKmpTextProjectionTest` and
`AsciidocKmpPreprocessorTest` pin the asciidoc-kmp side (author text, includes,
`leveloffset`/tags, conditionals). Inline rendering stays engine-specific.

## Status

- `0.1.4` published on Maven Central, catalogued in the workspace BOM/catalog
  (`workspace-bom`/`workspace-catalog` 0.0.176+).
- Working tree upgrades the engines to `asciidoc-kmp 0.3.0`
  (`InlineReplacement` author-text projection); the next release publishes it.
- US-0→US-5, US-7 and US-8 delivered. Remaining: US-6 — `document` adoption
  (diagnostics/structure, renderer unchanged).
- Consumer adoption (`hyperframes 0.0.22`) and the roadmap are tracked in
  `BACKLOG.adoc`.
