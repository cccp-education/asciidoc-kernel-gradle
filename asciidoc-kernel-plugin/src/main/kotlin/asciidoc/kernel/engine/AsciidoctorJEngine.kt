package asciidoc.kernel.engine

import asciidoc.kernel.AsciiDocAdmonition
import asciidoc.kernel.AsciiDocBlock
import asciidoc.kernel.AsciiDocBreak
import asciidoc.kernel.AsciiDocCapability
import asciidoc.kernel.AsciiDocContainer
import asciidoc.kernel.AsciiDocDescriptionList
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
import asciidoc.kernel.InlineText
import asciidoc.kernel.SourceLocation
import org.asciidoctor.Asciidoctor
import org.asciidoctor.Options
import org.asciidoctor.SafeMode
import org.asciidoctor.ast.Block
import org.asciidoctor.ast.DescriptionList
import org.asciidoctor.ast.Document
import org.asciidoctor.ast.ListItem
import org.asciidoctor.ast.Section
import org.asciidoctor.ast.StructuralNode
import org.asciidoctor.ast.Table

/**
 * AsciidoctorJ adapter (N2). The reference engine: the workspace already uses it
 * for the full AsciiDoc semantics. It maps the Asciidoctor AST to the neutral
 * kernel model; no Asciidoctor type leaves this class.
 */
public class AsciidoctorJEngine(
    private val asciidoctor: Asciidoctor = Asciidoctor.Factory.create(),
) : AsciiDocEngine {
    override val id: String = "asciidoctorj"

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
        val attributes = source.attributes + options.attributes
        val engineAttributes =
            org.asciidoctor.Attributes
                .builder()
                .apply { attributes.forEach { (key, value) -> attribute(key, value) } }
                .build()
        val builder =
            Options
                .builder()
                .safe(SafeMode.UNSAFE)
                .sourcemap(true)
                .attributes(engineAttributes)
        (options.baseDir ?: source.baseDir)?.let { builder.baseDir(it) }
        val document =
            try {
                asciidoctor.load(source.text, builder.build())
            } catch (e: Exception) {
                throw AsciiDocEngineException("AsciidoctorJ failed to read ${source.path}", e)
            }
        return AsciiDocResult(document = mapDocument(document, source.path))
    }

    private fun mapDocument(
        document: Document,
        sourcePath: String,
    ): AsciiDocDocument {
        val title = document.doctitle ?: document.title
        val authors = document.authors.map { it.fullName ?: it.firstName ?: "" }.filter { it.isNotBlank() }
        val attributes =
            document.attributes
                .mapNotNull { (key, value) -> value?.toString()?.let { key to it } }
                .toMap()
        return AsciiDocDocument(
            title = title,
            authors = authors,
            attributes = attributes,
            blocks = document.blocks.mapNotNull { mapNode(it, sourcePath) },
        )
    }

    private fun mapNode(
        node: StructuralNode,
        sourcePath: String,
    ): AsciiDocBlock? =
        when (node) {
            is Section ->
                AsciiDocSection(
                    level = node.level,
                    title = listOf(InlineText(plainTitle(node.title.orEmpty()))),
                    blocks = node.blocks.mapNotNull { mapNode(it, sourcePath) },
                    metadata = metadata(node),
                    location = location(node, sourcePath),
                )
            is org.asciidoctor.ast.List ->
                mapList(node, node.context == "olist", metadata(node), location(node, sourcePath))
            is Table ->
                mapTable(node, metadata(node), location(node, sourcePath))
            is DescriptionList ->
                mapDescriptionList(node, metadata(node), location(node, sourcePath), sourcePath)
            is Block -> mapBlock(node, sourcePath)
            else ->
                AsciiDocUnknownBlock(
                    name = node.nodeName ?: node.context ?: "unknown",
                    text = node.content?.toString().orEmpty(),
                    metadata = metadata(node),
                    location = location(node, sourcePath),
                )
        }

    private fun mapBlock(
        node: Block,
        sourcePath: String,
    ): AsciiDocBlock {
        val context = node.context ?: "block"
        val text = node.lines?.joinToString("\n").orEmpty()
        val meta = metadata(node)
        val location = location(node, sourcePath)
        return when (context) {
            "paragraph" -> AsciiDocParagraph(textToInlines(text), meta, location)
            "listing" -> AsciiDocListing(text, node.attributes["language"]?.toString(), meta, location)
            "literal", "pass", "stem", "verse" -> AsciiDocLiteral(text, meta, location)
            "open" -> AsciiDocContainer("open", node.blocks.mapNotNull { mapNode(it, sourcePath) }, meta, location)
            "admonition" -> AsciiDocAdmonition(node.style ?: "NOTE", node.blocks.mapNotNull { mapNode(it, sourcePath) }, meta, location)
            "example", "sidebar", "quote" -> AsciiDocContainer(context, node.blocks.mapNotNull { mapNode(it, sourcePath) }, meta, location)
            "ulist", "olist" -> mapList(node, context == "olist", meta, location)
            "dlist" -> mapDescriptionList(node, meta, location, sourcePath)
            "table" -> mapTable(node, meta, location)
            "image" -> AsciiDocImage(node.attributes["target"]?.toString().orEmpty(), stringAttributes(node), meta, location)
            "page_break", "thematic_break" -> AsciiDocBreak(context, meta, location)
            else -> AsciiDocUnknownBlock(context, text, meta, location)
        }
    }

    private fun mapList(
        node: StructuralNode,
        ordered: Boolean,
        meta: BlockMetadata?,
        location: SourceLocation?,
    ): AsciiDocBlock {
        val list =
            node as? org.asciidoctor.ast.List
                ?: return AsciiDocUnknownBlock("list", (node as? Block)?.lines?.joinToString("\n").orEmpty(), meta, location)
        val items = list.items.map { item -> textToInlines((item as? ListItem)?.text.orEmpty()) }
        return AsciiDocList(ordered, items, meta, location)
    }

    private fun mapDescriptionList(
        node: StructuralNode,
        meta: BlockMetadata?,
        location: SourceLocation?,
        sourcePath: String,
    ): AsciiDocBlock {
        val list =
            node as? DescriptionList
                ?: return AsciiDocUnknownBlock("dlist", (node as? Block)?.lines?.joinToString("\n").orEmpty(), meta, location)
        val items =
            list.items.map { entry ->
                AsciiDocDescriptionList.Item(
                    terms = entry.terms.map { textToInlines(it.text.orEmpty()) },
                    description = textToInlines(entry.description?.text.orEmpty()),
                    blocks =
                        entry.description
                            ?.blocks
                            ?.mapNotNull { mapNode(it, sourcePath) }
                            .orEmpty(),
                )
            }
        return AsciiDocDescriptionList(items, meta, location)
    }

    private fun mapTable(
        node: StructuralNode,
        meta: BlockMetadata?,
        location: SourceLocation?,
    ): AsciiDocBlock {
        val table =
            node as? Table
                ?: return AsciiDocUnknownBlock("table", (node as? Block)?.lines?.joinToString("\n").orEmpty(), meta, location)
        val header = table.header.flatMap { row -> row.cells.map { textToInlines(it.text.orEmpty()) } }
        val rows =
            (table.body + table.footer).map { row ->
                row.cells.map { textToInlines(it.text.orEmpty()) }
            }
        return AsciiDocTable(header, rows, meta, location)
    }

    private fun textToInlines(text: String): List<AsciiDocInline> = if (text.isEmpty()) emptyList() else listOf(InlineText(text))

    /**
     * Canonical plain-text projection of a title.
     *
     * AsciidoctorJ applies the `quotes` substitution (`'` → `&#8217;`) and
     * renders inline markup (`*b*` → `<strong>b</strong>`); asciidoc-kmp keeps
     * the source characters. The neutral model must not leak substitution
     * artifacts, so titles are stripped of HTML tags and their entities are
     * decoded back to the source-like characters (including smart punctuation).
     */
    private fun plainTitle(raw: String): String {
        var text = HTML_TAG.replace(raw, "")
        SMART_ENTITIES.forEach { (entity, replacement) -> text = text.replace(entity, replacement) }
        text =
            NUMERIC_ENTITY.replace(text) { match ->
                val token = match.groupValues[1]
                val code =
                    if (token.startsWith("x", ignoreCase = true)) {
                        token.drop(1).toIntOrNull(16)
                    } else {
                        token.toIntOrNull()
                    }
                code?.let { String(Character.toChars(it)) } ?: match.value
            }
        text =
            text
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
        return text.trim()
    }

    private fun metadata(node: StructuralNode): BlockMetadata? {
        val attributes = stringAttributes(node)
        val options = KNOWN_OPTIONS.filter { node.isOption(it) }
        val style = node.style?.takeIf { it.isNotBlank() }?.takeUnless { isDefaultStyle(it, node.context) }
        val hasMetadata =
            style != null ||
                node.id?.isNotBlank() == true ||
                node.roles.isNotEmpty() ||
                options.isNotEmpty() ||
                node.title?.isNotBlank() == true ||
                attributes.isNotEmpty()
        if (!hasMetadata) return null
        return BlockMetadata(
            style = style,
            id = node.id?.takeIf { it.isNotBlank() },
            roles = node.roles.orEmpty(),
            options = options,
            title = node.title?.takeIf { it.isNotBlank() }?.let(::plainTitle),
            named = attributes,
        )
    }

    private fun isDefaultStyle(
        style: String,
        context: String?,
    ): Boolean =
        context != null &&
            (
                style.equals(context, ignoreCase = true) ||
                    (context == "admonition" && style.equals("NOTE", ignoreCase = true)) ||
                    (context == "table" && style.equals("table", ignoreCase = true))
            )

    private fun stringAttributes(node: StructuralNode): Map<String, String> =
        node.attributes
            .mapNotNull { (key, value) -> value?.toString()?.let { key to it } }
            .toMap()

    private companion object {
        val KNOWN_OPTIONS = listOf("step", "header", "footer", "autowidth", "stretch", "unbreakable", "noheader", "nofooter")

        val HTML_TAG = Regex("<[^>]+>")
        val NUMERIC_ENTITY = Regex("""&#(x?[0-9a-fA-F]+);""")

        /** Asciidoctor's `quotes` substitution → source-like ASCII. */
        val SMART_ENTITIES =
            mapOf(
                "&#8217;" to "'",
                "&#8216;" to "'",
                "&#8220;" to "\"",
                "&#8221;" to "\"",
                "&#8212;" to "--",
                "&#8211;" to "-",
                "&#8230;" to "...",
            )
    }

    private fun location(
        node: StructuralNode,
        sourcePath: String,
    ): SourceLocation? =
        node.sourceLocation?.let { cursor ->
            SourceLocation(path = cursor.path?.takeUnless { it == "<stdin>" || it.isBlank() } ?: sourcePath, line = cursor.lineNumber)
        }
}
