package asciidoc.kernel.engine

import asciidoc.kernel.AsciiDocAdmonition
import asciidoc.kernel.AsciiDocBlock
import asciidoc.kernel.AsciiDocBreak
import asciidoc.kernel.AsciiDocCapability
import asciidoc.kernel.AsciiDocComment
import asciidoc.kernel.AsciiDocContainer
import asciidoc.kernel.AsciiDocDescriptionList
import asciidoc.kernel.AsciiDocDiagnostic
import asciidoc.kernel.AsciiDocDiagnosticSeverity
import asciidoc.kernel.AsciiDocDocument
import asciidoc.kernel.AsciiDocEngine
import asciidoc.kernel.AsciiDocEngineException
import asciidoc.kernel.AsciiDocImage
import asciidoc.kernel.AsciiDocInline
import asciidoc.kernel.AsciiDocList
import asciidoc.kernel.AsciiDocListing
import asciidoc.kernel.AsciiDocLiteral
import asciidoc.kernel.AsciiDocParagraph
import asciidoc.kernel.AsciiDocReadOptions
import asciidoc.kernel.AsciiDocResult
import asciidoc.kernel.AsciiDocSection
import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.AsciiDocTable
import asciidoc.kernel.AsciiDocUnknownBlock
import asciidoc.kernel.BlockMetadata
import asciidoc.kernel.InlineLineBreak
import asciidoc.kernel.InlineLink
import asciidoc.kernel.InlineMacro
import asciidoc.kernel.InlineRef
import asciidoc.kernel.InlineSpan
import asciidoc.kernel.InlineText
import asciidoc.kernel.SourceLocation
import org.markup.poet.asciidoc.asg.Block
import org.markup.poet.asciidoc.asg.BlockMacro
import org.markup.poet.asciidoc.asg.BlockMacroName
import org.markup.poet.asciidoc.asg.BreakBlock
import org.markup.poet.asciidoc.asg.CommentBlock
import org.markup.poet.asciidoc.asg.DListBlock
import org.markup.poet.asciidoc.asg.DiscreteHeading
import org.markup.poet.asciidoc.asg.IncludeBlock
import org.markup.poet.asciidoc.asg.Inline
import org.markup.poet.asciidoc.asg.LeafBlock
import org.markup.poet.asciidoc.asg.LeafBlockName
import org.markup.poet.asciidoc.asg.ListBlock
import org.markup.poet.asciidoc.asg.ListVariant
import org.markup.poet.asciidoc.asg.Location
import org.markup.poet.asciidoc.asg.ParentBlock
import org.markup.poet.asciidoc.asg.ParentBlockName
import org.markup.poet.asciidoc.asg.RawBlock
import org.markup.poet.asciidoc.asg.SectionBlock
import org.markup.poet.asciidoc.asg.TableBlock
import org.markup.poet.asciidoc.asg.plainText
import org.markup.poet.asciidoc.parser.DefaultAsciidocParser
import org.markup.poet.asciidoc.parser.ParseOptions
import org.markup.poet.asciidoc.preprocessor.PreprocessorSeverity
import java.io.File
import asciidoc.kernel.plainText as authorText
import org.markup.poet.asciidoc.asg.InlineMacro as AsgInlineMacro
import org.markup.poet.asciidoc.asg.InlineRef as AsgInlineRef
import org.markup.poet.asciidoc.asg.InlineReplacement as AsgInlineReplacement
import org.markup.poet.asciidoc.asg.InlineSpan as AsgInlineSpan
import org.markup.poet.asciidoc.asg.InlineText as AsgInlineText

/**
 * asciidoc-kmp adapter (N2).
 *
 * Since `asciidoc-parser:0.2.0` the parser runs its line-based preprocessor
 * when it gets [ParseOptions]: `include::` is resolved with `leveloffset`,
 * `tag`/`tags`, `lines`, `indent` and `opts=optional`, and `ifdef`/`ifndef`/
 * `ifeval` are evaluated, as Asciidoctor's reader does. The document has no
 * include or conditional node left (an include from a URL stays, with a
 * warning), and every location names the file and line the text comes from.
 *
 * Inline text is projected to the **author text**: the characters as written in the
 * source, before any substitution (no typographic replacement, no attribute
 * resolution). The parser's own source map (`ParseResult.sourceText`) gives that text
 * for every text node, so titles, paragraphs, nested spans and included files all share
 * the same projection — the same one [AsciidoctorJEngine] decodes back for titles.
 *
 * Since `asciidoc-parser:0.3.0` a typographic replacement (`'`, `--`, `...`, `(C)`, the
 * arrows) is its own inline node, [org.markup.poet.asciidoc.asg.InlineReplacement], with
 * the author's `source` and the rendered `value`; the adapter projects `source`, so the
 * author-text contract is unchanged across the 0.2.0 → 0.3.0 upgrade.
 */
public class AsciidocKmpEngine : AsciiDocEngine {
    override val id: String = "asciidoc-kmp"

    override val capabilities: Set<AsciiDocCapability> =
        setOf(
            AsciiDocCapability.READER,
            AsciiDocCapability.INCLUDES,
            AsciiDocCapability.SOURCE_LOCATIONS,
        )

    override fun read(
        source: AsciiDocSource,
        options: AsciiDocReadOptions,
    ): AsciiDocResult {
        val baseDir = options.baseDir ?: source.baseDir
        val rootPath = rootPath(source.path, baseDir)
        val parsed =
            try {
                DefaultAsciidocParser().parse(
                    source.text,
                    ParseOptions(
                        path = rootPath,
                        attributes = source.attributes + options.attributes,
                        readFile = { path -> readInclude(path, options, baseDir) },
                        maxIncludeDepth = MAX_INCLUDE_DEPTH,
                    ),
                )
            } catch (e: Exception) {
                throw AsciiDocEngineException("asciidoc-kmp parser failed on ${source.path}", e)
            }
        val context = Context(parsed::sourceText)
        val document =
            AsciiDocDocument(
                title =
                    parsed.document.header
                        ?.title
                        ?.let { mapInlines(it, context).authorText() },
                authors =
                    parsed.document.header
                        ?.authors
                        ?.map { it.fullname }
                        .orEmpty(),
                attributes = parsed.document.attributes,
                blocks = mapBlocks(parsed.document.blocks, source.path, context),
            )
        val diagnostics =
            parsed.errors.map {
                AsciiDocDiagnostic(AsciiDocDiagnosticSeverity.ERROR, SourceLocation(source.path, it.line), it.message)
            } +
                parsed.warnings.map {
                    AsciiDocDiagnostic(AsciiDocDiagnosticSeverity.WARNING, SourceLocation(source.path, it.line), it.message)
                } +
                parsed.diagnostics.map {
                    AsciiDocDiagnostic(
                        severity =
                            when (it.severity) {
                                PreprocessorSeverity.ERROR -> AsciiDocDiagnosticSeverity.ERROR
                                PreprocessorSeverity.WARNING -> AsciiDocDiagnosticSeverity.WARNING
                                PreprocessorSeverity.INFO -> AsciiDocDiagnosticSeverity.INFO
                            },
                        location = SourceLocation(if (it.path == rootPath) source.path else it.path, it.line),
                        message = it.message,
                    )
                }
        return AsciiDocResult(document, diagnostics)
    }

    private fun mapBlocks(
        blocks: List<Block>,
        path: String,
        context: Context,
    ): List<AsciiDocBlock> = blocks.map { block -> mapBlock(block, path, context) }

    /**
     * The text of an included file. The path is relative to the root directory
     * and never leaves it; the caller's resolver is asked first.
     */
    private fun readInclude(
        path: String,
        options: AsciiDocReadOptions,
        baseDir: File?,
    ): String? =
        options.includeResolver?.resolve(path)
            ?: baseDir
                ?.resolve(path)
                ?.takeIf { it.isFile }
                ?.readText()

    /** The path of the document relative to [baseDir], with forward slashes; its file name otherwise. */
    private fun rootPath(
        path: String,
        baseDir: File?,
    ): String {
        val file = File(path)
        val relative =
            baseDir?.let { dir ->
                runCatching { file.absoluteFile.relativeTo(dir.absoluteFile).invariantSeparatorsPath }.getOrNull()
            }
        return relative?.takeUnless { it.startsWith("..") } ?: file.name
    }

    private fun mapBlock(
        block: Block,
        path: String,
        context: Context,
    ): AsciiDocBlock =
        when (block) {
            is SectionBlock ->
                AsciiDocSection(
                    level = block.level,
                    title = mapInlines(block.title, context),
                    blocks = mapBlocks(block.blocks, path, context),
                    metadata = metadata(block.metadata, context),
                    location = location(block.location, path),
                )
            is LeafBlock -> mapLeaf(block, path, context)
            is ParentBlock -> mapParent(block, path, context)
            is ListBlock -> mapList(block, path, context)
            is DListBlock -> mapDList(block, path, context)
            is TableBlock -> mapTable(block, path, context)
            is BlockMacro ->
                if (block.name == BlockMacroName.IMAGE) {
                    AsciiDocImage(
                        target = block.target.orEmpty(),
                        attributes = metadata(block.metadata, context)?.named.orEmpty(),
                        metadata = metadata(block.metadata, context),
                        location = location(block.location, path),
                    )
                } else {
                    AsciiDocUnknownBlock(
                        name = "macro:${block.name.asgName}",
                        text = block.target.orEmpty(),
                        metadata = metadata(block.metadata, context),
                        location = location(block.location, path),
                    )
                }
            is BreakBlock -> AsciiDocBreak(block.variant.asgName, null, location(block.location, path))
            is DiscreteHeading ->
                AsciiDocSection(
                    level = block.level,
                    title = mapInlines(block.title, context),
                    blocks = emptyList(),
                    metadata = metadata(block.metadata, context),
                    location = location(block.location, path),
                )
            is CommentBlock -> AsciiDocComment(block.text, location(block.location, path))
            is RawBlock -> AsciiDocUnknownBlock("raw:${block.format}", block.content, null, location(block.location, path))
            // Only an include whose target is a URL stays as an IncludeBlock (the
            // preprocessor resolves file includes); it is surfaced, never resolved.
            is IncludeBlock -> AsciiDocUnknownBlock("include-url", block.path, null, location(block.location, path))
            else ->
                AsciiDocUnknownBlock(
                    name = block::class.simpleName ?: "unknown",
                    text = "",
                    location = location(block.location, path),
                )
        }

    private fun mapLeaf(
        block: LeafBlock,
        path: String,
        context: Context,
    ): AsciiDocBlock {
        val meta = metadata(block.metadata, context)
        val location = location(block.location, path)
        return when (block.name) {
            LeafBlockName.PARAGRAPH -> AsciiDocParagraph(mapInlines(block.inlines, context), meta, location)
            LeafBlockName.LISTING -> {
                val language =
                    block.metadata
                        ?.positional
                        ?.takeIf { it.firstOrNull() == "source" }
                        ?.getOrNull(1)
                        ?: block.metadata
                            ?.positional
                            ?.takeIf { it.size == 1 && it.first() !in BUILT_IN_STYLES }
                            ?.first()
                AsciiDocListing(plainText(block.inlines), language, meta, location)
            }
            LeafBlockName.LITERAL, LeafBlockName.PASS, LeafBlockName.STEM, LeafBlockName.VERSE ->
                AsciiDocLiteral(plainText(block.inlines), meta, location)
        }
    }

    private fun mapParent(
        block: ParentBlock,
        path: String,
        context: Context,
    ): AsciiDocBlock {
        val meta = metadata(block.metadata, context)
        val location = location(block.location, path)
        val children = mapBlocks(block.blocks, path, context)
        return when (block.name) {
            ParentBlockName.ADMONITION -> AsciiDocAdmonition(block.variant ?: "NOTE", children, meta?.copy(style = null), location)
            ParentBlockName.OPEN -> AsciiDocContainer("open", children, meta, location)
            ParentBlockName.EXAMPLE -> AsciiDocContainer("example", children, meta, location)
            ParentBlockName.SIDEBAR -> AsciiDocContainer("sidebar", children, meta, location)
            ParentBlockName.QUOTE -> AsciiDocContainer("quote", children, meta, location)
        }
    }

    private fun mapList(
        block: ListBlock,
        path: String,
        context: Context,
    ): AsciiDocBlock =
        AsciiDocList(
            ordered = block.variant == ListVariant.ORDERED,
            items = block.items.map { mapInlines(it.principal, context) },
            metadata = metadata(block.metadata, context),
            location = location(block.location, path),
        )

    private fun mapDList(
        block: DListBlock,
        path: String,
        context: Context,
    ): AsciiDocBlock =
        AsciiDocDescriptionList(
            items =
                block.items.map { item ->
                    AsciiDocDescriptionList.Item(
                        terms = item.terms.map { mapInlines(it, context) },
                        description = mapInlines(item.principal, context),
                        blocks = mapBlocks(item.blocks, path, context),
                    )
                },
            metadata = metadata(block.metadata, context),
            location = location(block.location, path),
        )

    private fun mapTable(
        block: TableBlock,
        path: String,
        context: Context,
    ): AsciiDocBlock =
        AsciiDocTable(
            header =
                block.header
                    ?.cells
                    ?.map { mapInlines(it.inlines, context) }
                    .orEmpty(),
            rows = block.rows.map { row -> row.cells.map { mapInlines(it.inlines, context) } },
            metadata = metadata(block.metadata, context),
            location = location(block.location, path),
        )

    /**
     * Projects the ASG inlines to the neutral model.
     *
     * A text node carries the **author text**: the source characters the parser's own
     * source map holds for the node's location, not the substituted value. A typographic
     * replacement node carries its author characters in [AsgInlineReplacement.source]
     * (`--`, `'`, `...`), which is the same author text — never the rendered `value`. This
     * is the single projection point, so titles, paragraphs and nested spans share it.
     */
    private fun mapInlines(
        inlines: List<Inline>,
        context: Context,
    ): List<AsciiDocInline> =
        inlines.map { inline ->
            when (inline) {
                is AsgInlineText -> InlineText(context.sourceText(inline.location) ?: inline.value)
                is AsgInlineReplacement -> InlineText(inline.source)
                is AsgInlineSpan -> InlineSpan(inline.variant.asgName, mapInlines(inline.inlines, context))
                is AsgInlineRef ->
                    if (inline.variant.asgName == "xref") {
                        InlineRef(inline.target, mapInlines(inline.inlines, context))
                    } else {
                        InlineLink(inline.target, mapInlines(inline.inlines, context))
                    }
                is AsgInlineMacro -> InlineMacro(inline.name, inline.target, inline.named)
                else -> {
                    val text = plainText(listOf(inline))
                    if (text == "\n") InlineLineBreak else InlineText(text)
                }
            }
        }

    private fun metadata(
        metadata: org.markup.poet.asciidoc.asg.BlockMetadata?,
        context: Context,
    ): BlockMetadata? {
        if (metadata == null) return null
        val namedRoles =
            (metadata.named["role"] ?: metadata.named["roles"])
                ?.split(',', ' ')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                .orEmpty()
        return BlockMetadata(
            style = metadata.positional.firstOrNull(),
            id = metadata.id,
            roles = (metadata.roles + namedRoles).distinct(),
            options = metadata.options,
            title = metadata.title?.let { mapInlines(it, context).authorText() },
            named = metadata.named,
        )
    }

    /** A position in an included file names that file; [path] is the document itself. */
    private fun location(
        location: Location?,
        path: String,
    ): SourceLocation? = location?.let { SourceLocation(it.start.file?.lastOrNull() ?: path, it.start.line) }

    private class Context(
        /** The parser's source map: the text the author wrote at a location. */
        val sourceText: (Location?) -> String?,
    )

    private companion object {
        const val MAX_INCLUDE_DEPTH = 32
        val BUILT_IN_STYLES = setOf("source", "listing", "literal", "verse", "quote", "pass", "stem", "example", "sidebar")
    }
}
