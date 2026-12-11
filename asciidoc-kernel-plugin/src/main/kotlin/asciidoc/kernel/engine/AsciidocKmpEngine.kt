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
import org.markup.poet.asciidoc.asg.ConditionalBlock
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
import org.markup.poet.asciidoc.asg.InlineMacro as AsgInlineMacro
import org.markup.poet.asciidoc.asg.InlineRef as AsgInlineRef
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
 */
class AsciidocKmpEngine : AsciiDocEngine {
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
        val context = Context(options, baseDir)
        val document =
            AsciiDocDocument(
                title =
                    parsed.document.header
                        ?.title
                        ?.let { sourceLike(plainText(it)) },
                authors =
                    parsed.document.header
                        ?.authors
                        ?.map { it.fullname }
                        .orEmpty(),
                attributes = parsed.document.attributes,
                blocks = mapBlocks(parsed.document.blocks, source.path, context, 0),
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
        depth: Int,
    ): List<AsciiDocBlock> =
        blocks.map { block -> mapBlock(block, path, context, depth) }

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
        depth: Int,
    ): AsciiDocBlock =
        when (block) {
            is SectionBlock ->
                AsciiDocSection(
                    level = block.level,
                    title = mapTitle(block.title),
                    blocks = mapBlocks(block.blocks, path, context, depth),
                    metadata = metadata(block.metadata),
                    location = location(block.location, path),
                )
            is LeafBlock -> mapLeaf(block, path)
            is ParentBlock -> mapParent(block, path, context, depth)
            is ListBlock -> mapList(block, path)
            is DListBlock -> mapDList(block, path, context, depth)
            is TableBlock -> mapTable(block, path)
            is BlockMacro ->
                if (block.name == BlockMacroName.IMAGE) {
                    AsciiDocImage(
                        target = block.target.orEmpty(),
                        attributes = metadata(block.metadata)?.named.orEmpty(),
                        metadata = metadata(block.metadata),
                        location = location(block.location, path),
                    )
                } else {
                    AsciiDocUnknownBlock(
                        name = "macro:${block.name.asgName}",
                        text = block.target.orEmpty(),
                        metadata = metadata(block.metadata),
                        location = location(block.location, path),
                    )
                }
            is BreakBlock -> AsciiDocBreak(block.variant.asgName, null, location(block.location, path))
            is DiscreteHeading ->
                AsciiDocSection(
                    level = block.level,
                    title = mapTitle(block.title),
                    blocks = emptyList(),
                    metadata = metadata(block.metadata),
                    location = location(block.location, path),
                )
            is CommentBlock -> AsciiDocComment(block.text, location(block.location, path))
            is ConditionalBlock ->
                AsciiDocContainer(
                    kind = "conditional:${block.variant.name.lowercase()}",
                    blocks = mapBlocks(block.blocks + block.elseBlocks, path, context, depth),
                    location = location(block.location, path),
                )
            is RawBlock -> AsciiDocUnknownBlock("raw:${block.format}", block.content, null, location(block.location, path))
            is IncludeBlock -> AsciiDocUnknownBlock("include-unresolved", block.path, null, location(block.location, path))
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
    ): AsciiDocBlock {
        val meta = metadata(block.metadata)
        val location = location(block.location, path)
        return when (block.name) {
            LeafBlockName.PARAGRAPH -> AsciiDocParagraph(mapInlines(block.inlines), meta, location)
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
        depth: Int,
    ): AsciiDocBlock {
        val meta = metadata(block.metadata)
        val location = location(block.location, path)
        val children = mapBlocks(block.blocks, path, context, depth)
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
    ): AsciiDocBlock =
        AsciiDocList(
            ordered = block.variant == ListVariant.ORDERED,
            items = block.items.map { mapInlines(it.principal) },
            metadata = metadata(block.metadata),
            location = location(block.location, path),
        )

    private fun mapDList(
        block: DListBlock,
        path: String,
        context: Context,
        depth: Int,
    ): AsciiDocBlock =
        AsciiDocDescriptionList(
            items =
                block.items.map { item ->
                    AsciiDocDescriptionList.Item(
                        terms = item.terms.map { mapInlines(it) },
                        description = mapInlines(item.principal),
                        blocks = mapBlocks(item.blocks, path, context, depth),
                    )
                },
            metadata = metadata(block.metadata),
            location = location(block.location, path),
        )

    private fun mapTable(
        block: TableBlock,
        path: String,
    ): AsciiDocBlock =
        AsciiDocTable(
            header =
                block.header
                    ?.cells
                    ?.map { mapInlines(it.inlines) }
                    .orEmpty(),
            rows = block.rows.map { row -> row.cells.map { mapInlines(it.inlines) } },
            metadata = metadata(block.metadata),
            location = location(block.location, path),
        )

    private fun mapInlines(inlines: List<Inline>): List<AsciiDocInline> =
        inlines.map { inline ->
            when (inline) {
                is AsgInlineText -> InlineText(inline.value)
                is AsgInlineSpan -> InlineSpan(inline.variant.asgName, mapInlines(inline.inlines))
                is AsgInlineRef ->
                    if (inline.variant.asgName == "xref") {
                        InlineRef(inline.target, mapInlines(inline.inlines))
                    } else {
                        InlineLink(inline.target, mapInlines(inline.inlines))
                    }
                is AsgInlineMacro -> InlineMacro(inline.name, inline.target, inline.named)
                else -> {
                    val text = plainText(listOf(inline))
                    if (text == "\n") InlineLineBreak else InlineText(text)
                }
            }
        }

    private fun metadata(metadata: org.markup.poet.asciidoc.asg.BlockMetadata?): BlockMetadata? {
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
            title = metadata.title?.let { sourceLike(plainText(it)) },
            named = metadata.named,
        )
    }

    /** A position in an included file names that file; [path] is the document itself. */
    private fun location(
        location: Location?,
        path: String,
    ): SourceLocation? = location?.let { SourceLocation(it.start.file?.lastOrNull() ?: path, it.start.line) }

    /**
     * Title inlines in the neutral, source-like form the kernel uses for titles.
     *
     * asciidoc-kmp applies the typographic replacements to titles, as
     * Asciidoctor does (`'` between letters becomes U+2019). [AsciidoctorJEngine]
     * decodes the same characters back for the neutral model; this does it for
     * the text nodes of the ASG.
     */
    private fun mapTitle(inlines: List<Inline>): List<AsciiDocInline> =
        mapInlines(inlines).map { if (it is InlineText) InlineText(sourceLike(it.value)) else it }

    private fun sourceLike(text: String): String =
        SMART_CHARACTERS.fold(text) { result, (smart, plain) -> result.replace(smart, plain) }

    private class Context(
        val options: AsciiDocReadOptions,
        val baseDir: File?,
    )

    private companion object {
        const val MAX_INCLUDE_DEPTH = 32

        /** The characters behind the entities that [AsciidoctorJEngine] decodes in titles. */
        val SMART_CHARACTERS =
            listOf(
                "\u2019" to "'",
                "\u2018" to "'",
                "\u201C" to "\"",
                "\u201D" to "\"",
                "\u2009\u2014\u2009" to " -- ",
                "\u2014\u200B" to "--",
                "\u2014" to "--",
                "\u2013" to "-",
                "\u2026\u200B" to "...",
                "\u2026" to "...",
            )
        val BUILT_IN_STYLES = setOf("source", "listing", "literal", "verse", "quote", "pass", "stem", "example", "sidebar")
    }
}
